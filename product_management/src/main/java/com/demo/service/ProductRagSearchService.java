package com.demo.service;

import com.demo.rag.dto.RagAnswerResponse;
import com.demo.rag.dto.RagChatMessage;
import com.demo.rag.dto.RagProductSearchResponse;

import java.io.InputStream;
import java.util.List;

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

    /**
     * 搜索商品（可指定是否混合检索）。
     */
    RagProductSearchResponse searchProducts(String query, Integer topK, Double minScore, Boolean hybrid);

    /**
     * 检索增强生成：返回中文答案和引用来源。
     */
    RagAnswerResponse answerProduct(String query, Integer topK, Double minScore);

    /**
     * 检索增强生成（支持多轮历史）。
     */
    RagAnswerResponse answerProduct(String query, Integer topK, Double minScore, List<RagChatMessage> history);

    /**
     * 流式检索增强生成：返回 SSE 字节流（调用方负责关闭）。
     */
    InputStream streamAnswer(String query, String roleCode, Integer topK, Double minScore);

    /**
     * 流式检索增强生成（支持多轮历史）。
     */
    InputStream streamAnswerPost(String query, String roleCode, Integer topK, Double minScore,
                                 List<RagChatMessage> history);
}