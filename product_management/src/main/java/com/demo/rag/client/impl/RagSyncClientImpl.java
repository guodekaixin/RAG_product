package com.demo.rag.client.impl;

import com.demo.config.properties.RagProperties;
import com.demo.rag.client.RagSyncClient;
import com.demo.rag.dto.RagAnswerRequest;
import com.demo.rag.dto.RagAnswerResponse;
import com.demo.rag.dto.RagChatMessage;
import com.demo.rag.dto.RagSyncCategoryRequest;
import com.demo.rag.dto.RagSyncProductRequest;
import com.demo.rag.dto.RagSyncResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import com.demo.rag.dto.RagSearchRequest;
import com.demo.rag.dto.RagSearchResponse;
import com.demo.rag.dto.RagDeleteProductRequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * RAG 同步客户端实现
 *
 * 作用：
 * 1. 使用 HTTP 调用外部 RAG 服务
 * 2. 当前只负责商品和分类同步接口
 * 3. 调用失败时返回失败结果，不直接抛异常中断主业务
 */
@Component
public class RagSyncClientImpl implements RagSyncClient {

    /**
     * RAG 模块配置对象
     * 从 application.yml 中读取 rag 开头的配置
     */
    private final RagProperties ragProperties;

    /**
     * HTTP 客户端实例
     * 用于向外部 RAG 服务发起 HTTP 请求
     */
    private final RestClient restClient;

    /**
     * 构造注入
     *
     * @param ragProperties      RAG 配置对象（包含 baseUrl、路径、超时等）
     * @param restClientBuilder  HTTP 客户端构建器（由 RestClientConfig 提供）
     */
    public RagSyncClientImpl(RagProperties ragProperties,
                             RestClient.Builder restClientBuilder) {
        this.ragProperties = ragProperties;

        // ↓ 使用 Builder 创建 RestClient 实例
        //   baseUrl 来自 application.yml 中的 rag.service-base-url
        //   例如：http://localhost:8001
        this.restClient = restClientBuilder
                .baseUrl(ragProperties.getServiceBaseUrl())
                .build();
    }

    /**
     * 同步单个商品到外部 RAG 服务
     *
     * 调用链路：
     * - 上游：ProductService.save/update() → ProductRagPrepareService.prepareProduct()
     *        → 【待接入】异步同步服务 → RagSyncClient.syncProduct()
     * - 下游：→ RestClient.post() [HTTP POST 请求]
     *        → 外部 RAG 服务 (http://localhost:8001/api/rag/sync/product)
     *        → RAG 服务生成向量并存储到 Qdrant
     *
     * @param productId 商品 ID
     * @return 同步响应对象（成功或失败）
     */
    @Override
    public RagSyncResponse syncProduct(Long productId) {
        // ↓ 步骤1：检查 RAG 功能是否启用
        if (!ragProperties.isEnabled()) {
            return RagSyncResponse.failed("RAG 功能未启用");
        }

        try {
            // ↓ 步骤2：构建请求对象
            RagSyncProductRequest request = new RagSyncProductRequest(productId);

            // ↓ 步骤3：发起 HTTP POST 请求到外部 RAG 服务
            //    POST http://localhost:8001/api/rag/sync/product
            //    Body: {"productId": 1001}
            RagSyncResponse response = restClient.post()
                    .uri(ragProperties.getSyncProductPath())  // ← /api/rag/sync/product
                    .body(request)                             // ← 请求体
                    .retrieve()                                // ← 发送请求并获取响应
                    .body(RagSyncResponse.class);              // ← 反序列化为 Java 对象

            // ↓ 步骤4：处理空响应（防御性编程）
            if (response == null) {
                return RagSyncResponse.failed("RAG 商品同步接口返回空响应");
            }

            // ↓ 步骤5：返回同步结果
            return response;
        } catch (RestClientException e) {
            // ↓ 步骤6：捕获网络异常，返回失败结果（不中断主业务流程）
            //    例如：连接超时、服务不可用等
            return RagSyncResponse.failed("调用 RAG 商品同步接口失败：" + e.getMessage());
        }
    }

    /**
     * 同步某个分类到外部 RAG 服务
     *
     * 调用链路：
     * - 上游：CategoryService.update() → ProductRagPrepareService.prepareProductsByCategory()
     *        → 【待接入】异步同步服务 → RagSyncClient.syncCategory()
     * - 下游：→ RestClient.post() [HTTP POST 请求]
     *        → 外部 RAG 服务 (http://localhost:8001/api/rag/sync/category)
     *        → RAG 服务批量刷新该分类下所有商品的向量
     *
     * @param categoryId 分类 ID
     * @return 同步响应对象（成功或失败）
     */
    @Override
    public RagSyncResponse syncCategory(Long categoryId) {
        // ↓ 步骤1：检查 RAG 功能是否启用
        if (!ragProperties.isEnabled()) {
            return RagSyncResponse.failed("RAG 功能未启用");
        }

        try {
            // ↓ 步骤2：构建请求对象
            RagSyncCategoryRequest request = new RagSyncCategoryRequest(categoryId);

            // ↓ 步骤3：发起 HTTP POST 请求到外部 RAG 服务
            //    POST http://localhost:8001/api/rag/sync/category
            //    Body: {"categoryId": 5}
            RagSyncResponse response = restClient.post()
                    .uri(ragProperties.getSyncCategoryPath())  // ← /api/rag/sync/category
                    .body(request)                              // ← 请求体
                    .retrieve()                                 // ← 发送请求并获取响应
                    .body(RagSyncResponse.class);               // ← 反序列化为 Java 对象

            // ↓ 步骤4：处理空响应（防御性编程）
            if (response == null) {
                return RagSyncResponse.failed("RAG 分类同步接口返回空响应");
            }

            // ↓ 步骤5：返回同步结果
            return response;
        } catch (RestClientException e) {
            // ↓ 步骤6：捕获网络异常，返回失败结果（不中断主业务流程）
            //    例如：连接超时、服务不可用等
            return RagSyncResponse.failed("调用 RAG 分类同步接口失败：" + e.getMessage());
        }
    }

    /**
     * 搜索产品（调用 RAG 服务）
     *
     * @param query     搜索查询文本
     * @param roleCode  用户角色编码，用于权限过滤
     * @param topK      返回的最大结果数量
     * @param minScore  最小相似度分数阈值
     * @return RAG 搜索结果响应对象
     */
    @Override
    public RagSearchResponse searchProducts(String query, String roleCode, Integer topK, Double minScore) {
        return searchProducts(query, roleCode, topK, minScore, null);
    }

    @Override
    public RagSearchResponse searchProducts(String query, String roleCode, Integer topK, Double minScore, Boolean hybrid) {
        // 检查 RAG 功能是否启用
        if (!ragProperties.isEnabled()) {
            RagSearchResponse response = new RagSearchResponse();
            response.setSuccess(false);
            response.setMessage("RAG 功能未启用");
            return response;
        }

        try {
            // 构建搜索请求对象
            RagSearchRequest request = new RagSearchRequest(
                    query,
                    roleCode,
                    topK,
                    minScore,
                    hybrid
            );

            // 调用 RAG 服务的搜索接口
            RagSearchResponse response = restClient.post()
                    .uri(ragProperties.getSearchPath()) // /api/rag/search
                    .body(request)
                    .retrieve()
                    .body(RagSearchResponse.class);

            // 处理空响应情况
            if (response == null) {
                RagSearchResponse emptyResponse = new RagSearchResponse();
                emptyResponse.setSuccess(false);
                emptyResponse.setMessage("RAG 搜索接口返回空响应");
                return emptyResponse;
            }

            return response;
        } catch (RestClientException e) {
            // 处理 REST 客户端异常
            RagSearchResponse response = new RagSearchResponse();
            response.setSuccess(false);
            response.setMessage("调用 RAG 搜索接口失败：" + e.getMessage());
            return response;
        }
    }
    @Override
    public RagSyncResponse deleteProduct(Long productId) {
        if (!ragProperties.isEnabled()) {
            return RagSyncResponse.failed("RAG 功能未启用");
        }

        try {
            RagDeleteProductRequest request = new RagDeleteProductRequest(productId);

            RagSyncResponse response = restClient.post()
                    .uri(ragProperties.getDeleteProductPath())
                    .body(request)
                    .retrieve()
                    .body(RagSyncResponse.class);

            if (response == null) {
                return RagSyncResponse.failed("RAG 商品删除接口返回空响应");
            }

            return response;
        } catch (RestClientException e) {
            return RagSyncResponse.failed("调用 RAG 商品删除接口失败：" + e.getMessage());
        }
    }

    /**
     * 检索增强生成：调用外部 RAG 服务返回答案和引用来源。
     */
    @Override
    public RagAnswerResponse answerProduct(String query, String roleCode, Integer topK, Double minScore) {
        return answerProduct(query, roleCode, topK, minScore, null);
    }

    @Override
    public RagAnswerResponse answerProduct(String query, String roleCode, Integer topK, Double minScore,
                                           java.util.List<RagChatMessage> history) {
        if (!ragProperties.isEnabled()) {
            return answerFailed("RAG 功能未启用");
        }

        try {
            RagAnswerRequest request = new RagAnswerRequest(query, roleCode, topK, minScore, history);

            RagAnswerResponse response = restClient.post()
                    .uri(ragProperties.getAnswerPath())
                    .body(request)
                    .retrieve()
                    .body(RagAnswerResponse.class);

            if (response == null) {
                return answerFailed("RAG 生成接口返回空响应");
            }

            return response;
        } catch (RestClientException e) {
            return answerFailed("调用 RAG 生成接口失败：" + e.getMessage());
        }
    }

    /**
     * 构造生成失败的降级响应。
     */
    private RagAnswerResponse answerFailed(String message) {
        RagAnswerResponse response = new RagAnswerResponse();
        response.setSuccess(false);
        response.setMessage(message);
        return response;
    }

    /**
     * 流式生成：直接打开到 FastAPI 的 SSE 连接，返回字节流，由 Controller 透传给前端。
     * 失败返回 null，由调用方兜底。
     */
    @Override
    public InputStream streamAnswer(String query, String roleCode, Integer topK, Double minScore) {
        if (!ragProperties.isEnabled()) {
            return null;
        }
        try {
            String url = ragProperties.getServiceBaseUrl()
                    + ragProperties.getAnswerStreamPath()
                    + "?query=" + URLEncoder.encode(query == null ? "" : query, StandardCharsets.UTF_8)
                    + "&roleCode=" + URLEncoder.encode(roleCode == null ? "USER" : roleCode, StandardCharsets.UTF_8)
                    + "&topK=" + (topK == null ? 5 : topK)
                    + "&minScore=" + (minScore == null ? 0.0 : minScore);

            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(ragProperties.getConnectTimeoutMs());
            connection.setReadTimeout(0); // 流式读取不设超时
            connection.setRequestProperty("Accept", "text/event-stream");
            return connection.getInputStream();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public InputStream streamAnswerPost(String query, String roleCode, Integer topK, Double minScore,
                                        java.util.List<RagChatMessage> history) {
        if (!ragProperties.isEnabled()) {
            return null;
        }
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("query", query);
            body.put("roleCode", roleCode == null ? "USER" : roleCode);
            body.put("topK", topK == null ? 5 : topK);
            body.put("minScore", minScore == null ? 0.0 : minScore);
            body.put("history", history == null ? Collections.emptyList() : history);
            byte[] payload = new ObjectMapper().writeValueAsBytes(body);

            String url = ragProperties.getServiceBaseUrl() + ragProperties.getAnswerStreamPath();
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(ragProperties.getConnectTimeoutMs());
            connection.setReadTimeout(0);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "text/event-stream");
            try (OutputStream os = connection.getOutputStream()) {
                os.write(payload);
            }
            return connection.getInputStream();
        } catch (Exception e) {
            return null;
        }
    }
}