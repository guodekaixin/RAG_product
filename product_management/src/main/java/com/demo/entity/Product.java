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

    @Size(max = 2000, message = "商品描述长度不能超过2000")
    private String description;

    /** 销售单位：件/斤/箱/袋 */
    private String unit;

    /** 品质等级：1特优 2优选 3标准 4家常 5其他 */
    private Integer conditionGrade;

    /** 产地 */
    private String origin;

    /** 规格 */
    private String specification;

    /** 保质期 */
    private String shelfLife;

    /** 发货地 */
    private String shippingPlace;

    /** 发货说明 */
    private String shippingDesc;

    /** 图片地址 JSON 数组 */
    private String imagesJson;

    /** 发布者用户 id */
    private Long ownerUserId;

    private Integer viewCount;

    private Integer wantCount;

    private Integer collectCount;

    private Integer likeCount;

    /** 逻辑删除：0 未删除 1 已删除 */
    private Integer deleted;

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
