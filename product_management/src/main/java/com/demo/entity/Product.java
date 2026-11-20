package com.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.*;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "商品名称不能为空")
    @Size(max = 100, message = "商品名称长度不能超过100")
    private String name;

    @NotNull(message = "商品价格不能为空")
    @DecimalMin(value = "0.01", message = "商品价格必须大于0")
    private BigDecimal price;

    @NotNull(message = "商品库存不能为空")
    @Min(value = 0, message = "商品库存不能小于0")
    private Integer stock;

    @NotNull(message = "商品状态不能为空")
    private Integer status;

    @NotNull(message = "商品分类不能为空")
    private Long categoryId;

    @Size(max = 255, message = "商品图片地址长度不能超过255")
    private String imageUrl;

    @Size(max = 255, message = "商品描述长度不能超过255")
    private String description;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 创建人 id
     *
     * 说明：
     * 1. 新增商品时自动填充
     * 2. 值来自当前登录用户的 userId
     */
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 修改人 id
     *
     * 说明：
     * 1. 新增商品时自动填充一次
     * 2. 修改商品时也会自动更新
     * 3. 值来自当前登录用户的 userId
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
}
