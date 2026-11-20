package com.demo.service;

import com.demo.rag.dto.RagSyncResponse;
import com.demo.rag.dto.RagBatchSyncResponse;

/**
 * 商品 RAG 同步服务
 *
 * 作用：
 * 1. 编排“调用外部 RAG 服务”和“更新本地同步状态”
 * 2. 让 Controller 不直接关心同步成功/失败后怎么处理数据库
 */
public interface ProductRagSyncService {

    /**
     * 同步单个商品到外部 RAG 服务
     *
     * @param productId 商品 ID
     * @return 外部 RAG 服务返回的同步结果
     */
    RagSyncResponse syncProduct(Long productId);

    /**
     * 重试同步所有待处理和失败的 RAG 文档
     * <p>
     * 查询所有 sync_status 为 PENDING 或 FAILED 的文档，
     * 批量调用外部 RAG 服务进行同步。
     *
     * @return 批量同步响应，包含成功/失败统计信息
     */
    RagBatchSyncResponse retryPendingAndFailed();

    /**
     * 重建所有产品的 RAG 索引
     * <p>
     * 遍历数据库中所有产品，重新生成 RAG 文档并同步到外部向量数据库。
     * 适用于初始化或全量重建场景。
     *
     * @return 批量同步响应，包含成功/失败统计信息
     */
    RagBatchSyncResponse rebuildAllProducts();

}