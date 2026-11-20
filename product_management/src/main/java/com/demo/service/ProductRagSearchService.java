package com.demo.service;

import com.demo.rag.dto.RagProductSearchResponse;

/**
 * 商品 RAG 搜索服务。
 *
 * 作用：
 * 1. 调用外部 RAG 服务获取 productId + score
 * 2. 回 MySQL 查询商品详情
 * 3. 组装成前端可直接展示的结果
 */
public interface ProductRagSearchService {

    RagProductSearchResponse searchProducts(String query, Integer topK, Double minScore);
}