package com.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("category")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称长度不能超过50")
    private String name;

    @Size(max = 255, message = "分类描述长度不能超过255")
    private String description;

    /** 父分类 id，0 表示一级分类 */
    private Long parentId;

    /** 层级：1 一级，2 二级 */
    private Integer level;

    @NotNull(message = "排序值不能为空")
    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    @NotNull(message = "分类状态不能为空")
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 创建人 id
     */
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 修改人 id
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    /** 子分类（非数据库字段，树形返回用） */
    @TableField(exist = false)
    private java.util.List<Category> children;
}