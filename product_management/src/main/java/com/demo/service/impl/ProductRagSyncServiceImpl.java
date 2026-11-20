package com.demo.service.impl;

import com.demo.rag.client.RagSyncClient;
import com.demo.rag.dto.RagBatchSyncResponse;
import com.demo.rag.dto.RagSyncResponse;
import com.demo.service.ProductRagDocService;
import com.demo.service.ProductRagPrepareService;
import com.demo.service.ProductRagSyncService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品 RAG 同步服务实现
 *
 * 作用：
 * 1. 调用外部 RAG 服务
 * 2. 根据调用结果更新 product_rag_doc 的同步状态
 */
@Service // Spring Boot 注解：把这个类注册成 Spring 容器里的 Service Bean
public class ProductRagSyncServiceImpl implements ProductRagSyncService {

    private final RagSyncClient ragSyncClient;
    private final ProductRagDocService productRagDocService;
    private final ProductRagPrepareService productRagPrepareService;

    /**
     * 构造方法注入
     *
     * Spring Boot 会自动把 RagSyncClientImpl 和 ProductRagDocServiceImpl 注入进来。
     */
    public ProductRagSyncServiceImpl(RagSyncClient ragSyncClient,
                                     ProductRagDocService productRagDocService,
                                     ProductRagPrepareService productRagPrepareService) {
        this.ragSyncClient = ragSyncClient;
        this.productRagDocService = productRagDocService;
        this.productRagPrepareService = productRagPrepareService;
    }

    /**
     * 同步单个商品
     *
     * 流程：
     * 1. 调用外部 RAG 服务
     * 2. 如果成功，标记本地 RAG 文档为 SUCCESS
     * 3. 如果失败，标记本地 RAG 文档为 FAILED
     */
    @Override // Java 注解：表示这里实现的是接口中的方法
    public RagSyncResponse syncProduct(Long productId) {
        RagSyncResponse response = ragSyncClient.syncProduct(productId);

        if (Boolean.TRUE.equals(response.getSuccess())) {
            productRagDocService.markSyncSuccess(
                    productId,
                    response.getEmbeddingModel(),
                    response.getQdrantPointId()
            );
        } else {
            productRagDocService.markSyncFailed(productId, response.getMessage());
        }

        return response;
    }
    /**
     * 批量同步产品到外部 RAG 服务
     * <p>
     * 遍历产品 ID 列表，逐个调用 syncProduct 方法进行同步，
     * 统计成功和失败的数量。
     *
     * @param productIds 需要同步的产品 ID 列表
     * @return 批量同步响应，包含成功数量和失败的产品 ID 列表
     */
    private RagBatchSyncResponse syncProducts(List<Long> productIds) {
        RagBatchSyncResponse batchResponse = new RagBatchSyncResponse();

        for (Long productId : productIds) {
            RagSyncResponse response = syncProduct(productId);

            if (Boolean.TRUE.equals(response.getSuccess())) {
                batchResponse.addSuccess();
            } else {
                batchResponse.addFailed(productId);
            }
        }

        return batchResponse;
    }

    /**
     * 重试同步所有待处理和失败的 RAG 文档
     * <p>
     * 从 product_rag_doc 表中查询所有 sync_status 为 PENDING 或 FAILED 的文档，
     * 提取产品 ID 后调用批量同步方法。
     *
     * @return 批量同步响应，包含成功数量和失败的产品 ID 列表
     */
    @Override
    public RagBatchSyncResponse retryPendingAndFailed() {
        List<Long> productIds = productRagDocService.listRetryableDocs()
                .stream()
                .map(doc -> doc.getProductId())
                .toList();

        return syncProducts(productIds);
    }

    /**
     * 重建所有产品的 RAG 索引
     * <p>
     * 首先调用 prepareAllProducts 准备所有产品的 RAG 文档元数据，
     * 然后调用批量同步方法将所有产品同步到外部向量数据库。
     * 适用于系统初始化或全量重建场景。
     *
     * @return 批量同步响应，包含成功数量和失败的产品 ID 列表
     */
    @Override
    public RagBatchSyncResponse rebuildAllProducts() {
        List<Long> productIds = productRagPrepareService.prepareAllProducts();

        return syncProducts(productIds);
    }
}