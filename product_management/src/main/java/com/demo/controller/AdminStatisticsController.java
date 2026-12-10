package com.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.common.Result;
import com.demo.entity.Order;
import com.demo.entity.Product;
import com.demo.entity.Category;
import com.demo.mapper.CategoryMapper;
import com.demo.mapper.OrderMapper;
import com.demo.mapper.ProductMapper;
import com.demo.mapper.UserMapper;
import com.demo.utils.PermissionUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台数据看板：商品/分类/用户/订单统计。
 */
@RestController
@RequestMapping("/admin/statistics")
public class AdminStatisticsController {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;

    public AdminStatisticsController(ProductMapper productMapper,
                                     CategoryMapper categoryMapper,
                                     UserMapper userMapper,
                                     OrderMapper orderMapper) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        PermissionUtils.requireAdmin();

        Map<String, Object> data = new HashMap<>();
        data.put("productCount", productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getDeleted, 0)));
        data.put("categoryCount", categoryMapper.selectCount(null));
        data.put("userCount", userMapper.selectCount(null));
        data.put("orderCount", orderMapper.selectCount(
                new LambdaQueryWrapper<Order>().eq(Order::getDeleted, 0)));

        Map<String, Long> statusCounts = new HashMap<>();
        statusCounts.put("unpaid", countStatus(0));
        statusCounts.put("paid", countStatus(1));
        statusCounts.put("canceled", countStatus(2));
        statusCounts.put("completed", countStatus(3));
        data.put("orderStatus", statusCounts);

        List<Order> salesOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getDeleted, 0)
                .in(Order::getStatus, 1, 3));
        BigDecimal totalSales = BigDecimal.ZERO;
        for (Order o : salesOrders) {
            if (o.getTotalAmount() != null) {
                totalSales = totalSales.add(o.getTotalAmount());
            }
        }
        data.put("totalSales", totalSales);
        return Result.success(data);
    }

    private Long countStatus(int status) {
        return orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getDeleted, 0)
                .eq(Order::getStatus, status));
    }

    /**
     * 分类浏览量统计（按商品 view_count 汇总，取前 10）
     */
    @GetMapping("/category-view")
    public Result<List<Map<String, Object>>> categoryView() {
        PermissionUtils.requireAdmin();
        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getDeleted, 0));
        Map<Long, long[]> agg = new HashMap<>();
        for (Product p : products) {
            if (p.getCategoryId() == null) {
                continue;
            }
            long[] v = agg.computeIfAbsent(p.getCategoryId(), k -> new long[2]);
            v[0] += p.getViewCount() == null ? 0 : p.getViewCount();
            v[1] += 1;
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Long, long[]> e : agg.entrySet()) {
            Category c = categoryMapper.selectById(e.getKey());
            Map<String, Object> m = new HashMap<>();
            m.put("categoryId", e.getKey());
            m.put("name", c == null ? "未分类" : c.getName());
            m.put("views", e.getValue()[0]);
            m.put("productCount", e.getValue()[1]);
            out.add(m);
        }
        out.sort((a, b) -> Long.compare((Long) b.get("views"), (Long) a.get("views")));
        return Result.success(out.size() > 10 ? out.subList(0, 10) : out);
    }
}
