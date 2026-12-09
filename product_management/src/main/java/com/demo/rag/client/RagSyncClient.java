package com.demo.rag.client;

import com.demo.rag.dto.RagAnswerResponse;
import com.demo.rag.dto.RagChatMessage;
import com.demo.rag.dto.RagSearchResponse;
import com.demo.rag.dto.RagSyncResponse;

import java.io.InputStream;

/**
 * RAG 同步客户端接口
 *
 * 作用：
 * 1. 定义 Spring Boot 调用外部 RAG 服务的能力
 * 2. 隐藏具体 HTTP 调用细节
 * 3. 后续业务层只依赖这个接口，不关心底层用 RestClient 还是别的工具
 */
public interface RagSyncClient {

    /**
     * 通知外部 RAG 服务同步单个商品
     */
    RagSyncResponse syncProduct(Long productId);

    /**
     * 通知外部 RAG 服务同步某个分类下的商品
     */
    RagSyncResponse syncCategory(Long categoryId);

    /**
     * 调用外部 RAG 服务执行语义搜索。
     */
    RagSearchResponse searchProducts(String query, String roleCode, Integer topK, Double minScore);

    /**
     * 搜索产品（可指定是否混合检索）。
     */
    RagSearchResponse searchProducts(String query, String roleCode, Integer topK, Double minScore, Boolean hybrid);

    /**
     * 通知外部 RAG 服务删除单个商品 point。
     */
    RagSyncResponse deleteProduct(Long productId);

    /**
     * 调用外部 RAG 服务执行检索增强生成，返回答案和引用来源。
     */
    RagAnswerResponse answerProduct(String query, String roleCode, Integer topK, Double minScore);

    /**
     * 检索增强生成（支持多轮历史）。
     */
    RagAnswerResponse answerProduct(String query, String roleCode, Integer topK, Double minScore,
                                    java.util.List<RagChatMessage> history);

    /**
     * 流式检索增强生成：返回 SSE 字节流（调用方负责关闭）。
     */
    InputStream streamAnswer(String query, String roleCode, Integer topK, Double minScore);

    /**
     * 流式检索增强生成（支持多轮历史）：POST JSON 到 FastAPI。
     */
    InputStream streamAnswerPost(String query, String roleCode, Integer topK, Double minScore,
                                 java.util.List<RagChatMessage> history);
}