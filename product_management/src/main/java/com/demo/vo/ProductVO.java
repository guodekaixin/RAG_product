package com.demo.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品视图对象
 */

@Data
public class ProductVO {

    private Long id;

    private String name;

    private BigDecimal price;

    private Integer stock;

    private Integer status;

    private Long categoryId;

    private String categoryName;

    private String imageUrl;

    private String description;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}