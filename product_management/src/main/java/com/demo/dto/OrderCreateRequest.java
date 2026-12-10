package com.demo.dto;

import lombok.Data;

/**
 * 下单请求：选商品 + 数量 + 地址。
 */
@Data
public class OrderCreateRequest {

    private Long productId;

    private Integer quantity = 1;

    private Long addressId;

    private String remark;
}
