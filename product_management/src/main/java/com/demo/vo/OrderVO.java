package com.demo.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderVO {

    private Long id;

    private String orderNo;

    private Long productId;

    private String productName;

    private String productImage;

    private BigDecimal productPrice;

    private Integer quantity;

    private BigDecimal totalAmount;

    private String address;

    private String contactName;

    private String contactPhone;

    private String remark;

    private Integer status;

    private LocalDateTime paymentTime;

    private LocalDateTime createTime;
}
