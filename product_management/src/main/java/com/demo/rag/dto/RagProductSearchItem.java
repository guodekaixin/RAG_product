package com.demo.rag.dto;

import com.demo.vo.ProductVO;
import lombok.Data;

/**
 * RAG 商品搜索结果项。
 *
 * 作用：
 * 1. product 保存 MySQL 中的真实商品详情
 * 2. score 保存 Qdrant 返回的相似度分数
 */
@Data
public class RagProductSearchItem {

    /**
     * 商品完整详情，来自 MySQL。
     */
    private ProductVO product;

    /**
     * 向量检索相似度分数，来自 Qdrant。
     */
    private Double score;

    /**
     * 可见范围，来自 Qdrant payload。
     */
    private String visibilityScope;
}