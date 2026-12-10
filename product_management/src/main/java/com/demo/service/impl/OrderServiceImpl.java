package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.ResultCode;
import com.demo.dto.OrderCreateRequest;
import com.demo.entity.Address;
import com.demo.entity.Order;
import com.demo.entity.Product;
import com.demo.exception.BusinessException;
import com.demo.mapper.AddressMapper;
import com.demo.mapper.OrderMapper;
import com.demo.mapper.ProductMapper;
import com.demo.service.NotificationService;
import com.demo.service.OrderService;
import com.demo.vo.OrderVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderServiceImpl implements OrderService {

    private static final int UNPAID = 0;
    private static final int PAID = 1;
    private static final int CANCELED = 2;
    private static final int COMPLETED = 3;

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final AddressMapper addressMapper;
    private final NotificationService notificationService;

    public OrderServiceImpl(OrderMapper orderMapper, ProductMapper productMapper,
                            AddressMapper addressMapper, NotificationService notificationService) {
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.addressMapper = addressMapper;
        this.notificationService = notificationService;
    }

    @Override
    public OrderVO create(Long userId, OrderCreateRequest request) {
        int qty = request.getQuantity() == null ? 1 : request.getQuantity();
        if (qty <= 0) {
            throw new BusinessException(ResultCode.ERROR, "购买数量必须大于 0");
        }
        Product product = productMapper.selectById(request.getProductId());
        if (product == null || !Objects.equals(product.getStatus(), 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在或已下架");
        }
        if (product.getStock() == null || product.getStock() < qty) {
            throw new BusinessException(ResultCode.ERROR, "库存不足");
        }
        Address address = addressMapper.selectById(request.getAddressId());
        if (address == null || !userId.equals(address.getUserId())
                || Integer.valueOf(1).equals(address.getDeleted())) {
            throw new BusinessException(ResultCode.ERROR, "收货地址无效");
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setProductId(product.getId());
        order.setProductPrice(product.getPrice());
        order.setQuantity(qty);
        order.setTotalAmount(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        order.setAddress(address.getAddress());
        order.setContactName(address.getContactName());
        order.setContactPhone(address.getContactPhone());
        order.setRemark(request.getRemark());
        order.setStatus(UNPAID);
        order.setDeleted(0);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());

        // 扣库存（带条件，避免超卖）
        int rows = productMapper.update(null, new UpdateWrapper<Product>()
                .eq("id", product.getId()).ge("stock", qty)
                .setSql("stock = stock - " + qty));
        if (rows == 0) {
            throw new BusinessException(ResultCode.ERROR, "库存不足");
        }

        orderMapper.insert(order);
        notifySeller(order, "新订单", "商品「" + product.getName() + "」收到新订单，数量 " + qty);
        return toVO(order);
    }

    @Override
    public Page<OrderVO> pageMy(Long userId, Integer status, long pageNum, long pageSize) {
        LambdaQueryWrapper<Order> w = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .eq(Order::getDeleted, 0)
                .orderByDesc(Order::getCreateTime);
        if (status != null) {
            w.eq(Order::getStatus, status);
        }
        return pageOf(w, pageNum, pageSize);
    }

    @Override
    public Page<OrderVO> pageSale(Long userId, Integer status, long pageNum, long pageSize) {
        List<Product> mine = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getOwnerUserId, userId));
        List<Long> ids = new ArrayList<>();
        for (Product p : mine) {
            ids.add(p.getId());
        }
        if (ids.isEmpty()) {
            Page<OrderVO> empty = new Page<>(pageNum, pageSize);
            empty.setRecords(new ArrayList<>());
            return empty;
        }
        LambdaQueryWrapper<Order> w = new LambdaQueryWrapper<Order>()
                .in(Order::getProductId, ids)
                .eq(Order::getDeleted, 0)
                .orderByDesc(Order::getCreateTime);
        if (status != null) {
            w.eq(Order::getStatus, status);
        }
        return pageOf(w, pageNum, pageSize);
    }

    @Override
    public OrderVO detail(Long userId, Long orderId) {
        return toVO(requireVisible(userId, orderId));
    }

    @Override
    public OrderVO cancel(Long userId, Long orderId) {
        Order order = requireBuyer(userId, orderId);
        if (!Objects.equals(order.getStatus(), UNPAID)) {
            throw new BusinessException(ResultCode.ERROR, "仅未支付订单可取消");
        }
        order.setStatus(CANCELED);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        productMapper.update(null, new UpdateWrapper<Product>()
                .eq("id", order.getProductId())
                .setSql("stock = stock + " + order.getQuantity()));
        notifySeller(order, "订单已取消", "订单 " + order.getOrderNo() + " 已被买家取消");
        return toVO(order);
    }

    @Override
    public OrderVO pay(Long userId, Long orderId) {
        Order order = requireBuyer(userId, orderId);
        if (!Objects.equals(order.getStatus(), UNPAID)) {
            throw new BusinessException(ResultCode.ERROR, "仅未支付订单可支付");
        }
        order.setStatus(PAID);
        order.setPaymentTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        notifySeller(order, "订单已支付", "订单 " + order.getOrderNo() + " 买家已付款，请及时发货");
        return toVO(order);
    }

    @Override
    public OrderVO complete(Long userId, Long orderId) {
        Order order = requireBuyer(userId, orderId);
        if (!Objects.equals(order.getStatus(), PAID)) {
            throw new BusinessException(ResultCode.ERROR, "仅已支付订单可完成");
        }
        order.setStatus(COMPLETED);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        notifySeller(order, "订单已完成", "订单 " + order.getOrderNo() + " 已完成，买家可评价");
        return toVO(order);
    }

    @Override
    public Page<OrderVO> pageAll(Integer status, long pageNum, long pageSize) {
        LambdaQueryWrapper<Order> w = new LambdaQueryWrapper<Order>()
                .eq(Order::getDeleted, 0)
                .orderByDesc(Order::getCreateTime);
        if (status != null) {
            w.eq(Order::getStatus, status);
        }
        return pageOf(w, pageNum, pageSize);
    }

    private void notifySeller(Order order, String title, String content) {
        Product p = productMapper.selectById(order.getProductId());
        if (p == null || p.getOwnerUserId() == null) {
            return;
        }
        if (p.getOwnerUserId().equals(order.getUserId())) {
            return;
        }
        notificationService.create(p.getOwnerUserId(), title, content);
    }

    @Override
    public void delete(Long userId, Long orderId) {
        Order order = requireBuyer(userId, orderId);
        if (!Objects.equals(order.getStatus(), CANCELED) && !Objects.equals(order.getStatus(), COMPLETED)) {
            throw new BusinessException(ResultCode.ERROR, "仅已取消或已完成订单可删除");
        }
        Order update = new Order();
        update.setId(orderId);
        update.setDeleted(1);
        orderMapper.updateById(update);
    }

    private Page<OrderVO> pageOf(LambdaQueryWrapper<Order> wrapper, long pageNum, long pageSize) {
        Page<Order> page = new Page<>(pageNum, pageSize);
        orderMapper.selectPage(page, wrapper);
        Page<OrderVO> out = new Page<>(pageNum, pageSize);
        out.setTotal(page.getTotal());
        List<OrderVO> items = new ArrayList<>();
        for (Order o : page.getRecords()) {
            items.add(toVO(o));
        }
        out.setRecords(items);
        return out;
    }

    private Order requireBuyer(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || Integer.valueOf(1).equals(order.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "订单不存在");
        }
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该订单");
        }
        return order;
    }

    private Order requireVisible(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || Integer.valueOf(1).equals(order.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "订单不存在");
        }
        Product product = productMapper.selectById(order.getProductId());
        boolean seller = product != null && userId.equals(product.getOwnerUserId());
        if (!userId.equals(order.getUserId()) && !seller) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看该订单");
        }
        return order;
    }

    private OrderVO toVO(Order o) {
        OrderVO vo = new OrderVO();
        vo.setId(o.getId());
        vo.setOrderNo(o.getOrderNo());
        vo.setProductId(o.getProductId());
        vo.setProductPrice(o.getProductPrice());
        vo.setQuantity(o.getQuantity());
        vo.setTotalAmount(o.getTotalAmount());
        vo.setAddress(o.getAddress());
        vo.setContactName(o.getContactName());
        vo.setContactPhone(o.getContactPhone());
        vo.setRemark(o.getRemark());
        vo.setStatus(o.getStatus());
        vo.setPaymentTime(o.getPaymentTime());
        vo.setCreateTime(o.getCreateTime());
        Product p = productMapper.selectById(o.getProductId());
        if (p != null) {
            vo.setProductName(p.getName());
            vo.setProductImage(p.getImageUrl());
        }
        return vo;
    }

    private String generateOrderNo() {
        String ts = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        return "ORD" + ts + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
