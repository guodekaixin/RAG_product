package com.demo.service.impl;

import com.demo.rag.client.RagSyncClient;
import com.demo.rag.dto.RagAnswerResponse;
import com.demo.rag.dto.RagChatMessage;
import com.demo.rag.dto.RagProductSearchItem;
import com.demo.rag.dto.RagProductSearchResponse;

import java.io.InputStream;
import com.demo.rag.dto.RagSearchItem;
import com.demo.rag.dto.RagSearchResponse;
import com.demo.service.ProductRagSearchService;
import com.demo.service.ProductService;
import com.demo.utils.UserContext;
import com.demo.vo.ProductVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品 RAG 搜索服务实现类
 * 
 * 该服务实现了基于 RAG（检索增强生成）的商品搜索功能，采用两阶段搜索策略：
 * 1. 第一阶段：调用 FastAPI RAG 服务进行向量相似度检索，获取相关商品 ID 列表
 * 2. 第二阶段：根据商品 ID 从 MySQL 数据库中查询完整的商品详情信息
 * 
 * 这种设计结合了向量搜索的语义理解能力和关系数据库的数据完整性优势。
 */
@Service
public class ProductRagSearchServiceImpl implements ProductRagSearchService {

    /**
     * RAG 同步客户端，用于调用外部 FastAPI RAG 服务
     */
    private final RagSyncClient ragSyncClient;
    
    /**
     * 商品服务，用于从 MySQL 数据库查询商品详细信息
     */
    private final ProductService productService;

    /**
     * 构造函数注入依赖
     *
     * @param ragSyncClient RAG 同步客户端，用于调用向量搜索服务
     * @param productService 商品服务，用于查询商品详细信息
     */
    public ProductRagSearchServiceImpl(RagSyncClient ragSyncClient,
                                       ProductService productService) {
        this.ragSyncClient = ragSyncClient;
        this.productService = productService;
    }

    /**
     * 执行商品 RAG 搜索
     * 
     * 搜索流程：
     * 1. 获取当前用户的角色编码，用于权限控制
     * 2. 调用 RAG 服务进行向量相似度搜索，返回相关商品 ID 和相似度分数
     * 3. 根据商品 ID 从 MySQL 数据库查询完整的商品信息
     * 4. 组装搜索结果，包含商品详情、相似度分数和可见性范围
     *
     * @param query     用户输入的搜索查询文本，将被转换为向量进行相似度匹配
     * @param topK      返回的最大结果数量，限制搜索结果条数
     * @param minScore  最小相似度分数阈值（0-1之间），过滤低相关度的结果
     * @return          RAG 商品搜索结果响应对象，包含匹配的商品列表及其元数据
     */
    @Override
    public RagProductSearchResponse searchProducts(String query, Integer topK, Double minScore) {
        return searchProducts(query, topK, minScore, null);
    }

    @Override
    public RagProductSearchResponse searchProducts(String query, Integer topK, Double minScore, Boolean hybrid) {
        // 从用户上下文中获取当前用户的角色编码，用于后续的权限过滤
        String roleCode = UserContext.getRoleCode();

        // 第一步：调用 FastAPI RAG 服务，执行向量相似度检索
        // RAG 服务会将查询文本转换为向量，在向量数据库中查找最相似的商品文档
        // 返回结果包含商品 ID、相似度分数和可见性范围等元数据
        RagSearchResponse ragResponse = ragSyncClient.searchProducts(
                query,
                roleCode,
                topK,
                minScore,
                hybrid
        );

        // 创建响应对象，复制基础字段
        RagProductSearchResponse response = new RagProductSearchResponse();
        response.setSuccess(ragResponse.getSuccess());
        response.setMessage(ragResponse.getMessage());
        response.setQuery(ragResponse.getQuery());
        response.setMinScore(ragResponse.getMinScore());

        // 初始化商品搜索结果列表
        List<RagProductSearchItem> items = new ArrayList<>();

        // 如果 RAG 服务未返回任何匹配项，直接返回空结果
        if (ragResponse.getItems() == null || ragResponse.getItems().isEmpty()) {
            response.setItems(items);
            return response;
        }

        // 第二步：根据 productId 从 MySQL 数据库查询真实商品的详细信息
        // 这一步确保了返回的数据是最新的、完整的，并且符合业务逻辑
        for (RagSearchItem ragItem : ragResponse.getItems()) {
            // 通过商品 ID 查询完整的商品信息（包括名称、描述、价格、图片等）
            ProductVO product = productService.getDetailById(ragItem.getProductId());

            // 构建 RAG 商品搜索项，组合商品详情和 RAG 元数据
            RagProductSearchItem item = new RagProductSearchItem();
            item.setProduct(product);                        // 设置商品详细信息
            item.setScore(ragItem.getScore());               // 设置相似度分数
            item.setVisibilityScope(ragItem.getVisibilityScope()); // 设置可见性范围

            items.add(item);
        }

        // 设置最终的商品搜索结果列表
        response.setItems(items);
        return response;
    }

    /**
     * 检索增强生成：调用外部 RAG 服务，返回中文答案和引用来源。
     */
    @Override
    public RagAnswerResponse answerProduct(String query, Integer topK, Double minScore) {
        // 从用户上下文获取角色，交给 RAG 服务做可见性过滤
        String roleCode = UserContext.getRoleCode();
        return ragSyncClient.answerProduct(query, roleCode, topK, minScore);
    }

    @Override
    public InputStream streamAnswer(String query, String roleCode, Integer topK, Double minScore) {
        return ragSyncClient.streamAnswer(query, roleCode, topK, minScore);
    }

    @Override
    public RagAnswerResponse answerProduct(String query, Integer topK, Double minScore, List<RagChatMessage> history) {
        String roleCode = UserContext.getRoleCode();
        return ragSyncClient.answerProduct(query, roleCode, topK, minScore, history);
    }

    @Override
    public InputStream streamAnswerPost(String query, String roleCode, Integer topK, Double minScore,
                                        List<RagChatMessage> history) {
        return ragSyncClient.streamAnswerPost(query, roleCode, topK, minScore, history);
    }
}