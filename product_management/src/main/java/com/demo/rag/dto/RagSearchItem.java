package com.demo.rag.dto;

import lombok.Data;

/**
 * RAG 语义搜索单条结果。
 */
@Data
public class RagSearchItem {

    /**
     * 命中的商品 ID。
     */
    private Long productId;

    /**
     * Qdrant 返回的相似度分数。
     */
    private Double score;

    /**
     * 可见范围：PUBLIC 或 ADMIN_ONLY。
     */
    private String visibilityScope;

    /**
     * 商品 RAG 文档预览。
     */
    private String sourceTextPreview;
}