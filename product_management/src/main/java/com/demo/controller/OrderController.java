package com.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.Result;
import com.demo.dto.OrderCreateRequest;
import com.demo.service.OrderService;
import com.demo.utils.UserContext;
import com.demo.vo.OrderVO;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public Result<OrderVO> create(@RequestBody OrderCreateRequest request) {
        return Result.success(orderService.create(UserContext.getUserId(), request));
    }

    @GetMapping("/page")
    public Result<Page<OrderVO>> pageMy(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(orderService.pageMy(UserContext.getUserId(), status, pageNum, pageSize));
    }

    @GetMapping("/sale/page")
    public Result<Page<OrderVO>> pageSale(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(orderService.pageSale(UserContext.getUserId(), status, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public Result<OrderVO> detail(@PathVariable Long id) {
        return Result.success(orderService.detail(UserContext.getUserId(), id));
    }

    @PutMapping("/{id}/cancel")
    public Result<OrderVO> cancel(@PathVariable Long id) {
        return Result.success(orderService.cancel(UserContext.getUserId(), id));
    }

    @PutMapping("/{id}/pay")
    public Result<OrderVO> pay(@PathVariable Long id) {
        return Result.success(orderService.pay(UserContext.getUserId(), id));
    }

    @PutMapping("/{id}/complete")
    public Result<OrderVO> complete(@PathVariable Long id) {
        return Result.success(orderService.complete(UserContext.getUserId(), id));
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        orderService.delete(UserContext.getUserId(), id);
        return Result.success("订单已删除");
    }
}
