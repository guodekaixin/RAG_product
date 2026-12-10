package com.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("orders")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long productId;

    private BigDecimal productPrice;

    private Integer quantity;

    private BigDecimal totalAmount;

    private String address;

    private String contactName;

    private String contactPhone;

    private String remark;

    /** 0未支付 1已支付 2已取消 3已完成 */
    private Integer status;

    private LocalDateTime paymentTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
