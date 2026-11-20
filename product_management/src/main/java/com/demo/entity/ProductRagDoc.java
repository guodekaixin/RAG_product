package com.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品 RAG 文档元数据实体
 *
 * 作用：
 * 1. 对应 MySQL 中的 product_rag_doc 表
 * 2. 保存商品标准文档、同步状态、Qdrant 点位信息
 */
@Data
@TableName("product_rag_doc")
public class ProductRagDoc {
    /**
     * 这里直接使用商品ID作为主键
     * 因为一条商品只对应一条RAG文档元数据
     */
    @TableId(value = "product_id", type = IdType.INPUT)
    private Long productId;

    /**
     * 标准商品文档文本，后续会拿它生成 embedding
     */
    private String sourceText;

    /**
     * sourceText 的哈希值，用于判断文本是否变化
     */
    private String sourceHash;

    /**
     * 可见范围，例如 PUBLIC / ADMIN_ONLY
     */
    private String visibilityScope;

    /**
     * 当前同步状态，例如 PENDING / SUCCESS / FAILED
     */
    private String syncStatus;

    /**
     * 记录使用的 embedding 模型名称
     */
    private String embeddingModel;

    /**
     * Qdrant 中对应 point 的 id
     */
    private String qdrantPointId;

    /**
     * 最近成功同步时间
     */
    private LocalDateTime lastSyncedAt;

    /**
     * 最近一次同步失败原因
     */
    private String lastError;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}


