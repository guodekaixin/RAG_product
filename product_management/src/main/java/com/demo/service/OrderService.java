package com.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.dto.OrderCreateRequest;
import com.demo.vo.OrderVO;

public interface OrderService {

    OrderVO create(Long userId, OrderCreateRequest request);

    Page<OrderVO> pageMy(Long userId, Integer status, long pageNum, long pageSize);

    Page<OrderVO> pageSale(Long userId, Integer status, long pageNum, long pageSize);

    Page<OrderVO> pageAll(Integer status, long pageNum, long pageSize);

    OrderVO detail(Long userId, Long orderId);

    OrderVO cancel(Long userId, Long orderId);

    OrderVO pay(Long userId, Long orderId);

    OrderVO complete(Long userId, Long orderId);

    void delete(Long userId, Long orderId);
}
