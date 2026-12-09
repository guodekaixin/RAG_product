package com.demo.controller;

import com.demo.common.Result;
import com.demo.entity.ProductRagDoc;
import com.demo.rag.client.RagSyncClient;
import com.demo.rag.dto.RagSyncResponse;
import com.demo.service.ProductRagDocService;
import com.demo.service.ProductRagSyncService;
import com.demo.utils.PermissionUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.demo.rag.dto.RagBatchSyncResponse;

import java.util.List;


/**
 * RAG 调试接口
 *
 * 作用：
 * 1. 临时验证 Spring Boot 是否能调用外部 RAG 服务
 * 2. 验证 RAG 服务未启动时，主系统不会崩溃
 * 3. 后续正式接入业务流程后，这个类可以删除
 */
@RestController
@RequestMapping("/debug/rag")
public class RagDebugController{
    private final ProductRagSyncService productRagSyncService;
    private final ProductRagDocService productRagDocService;
    /**
     * 构造方法注入 RagSyncClient
     *
     * 作用：
     * Spring 启动时会自动把 RagSyncClientImpl 注入进来。
     */
    public RagDebugController(ProductRagSyncService productRagSyncService,
                              ProductRagDocService productRagDocService) {
        this.productRagSyncService  = productRagSyncService;
        this.productRagDocService = productRagDocService;
    }

    /**
     * 查询全部商品 RAG 同步状态，供后台 RAG 运维表格展示。
     */
    @GetMapping("/status")
    public Result<List<ProductRagDoc>> status() {
        PermissionUtils.requireAdmin();
        return Result.success(productRagDocService.listAll());
    }

    /**
     * 手动触发单个商品同步
     *
     * 请求示例：
     * POST /debug/rag/sync-product/1001
     *
     * @param productId 商品ID
     * @return 外部
     */
    @PostMapping("/sync-product/{productId}")
    public Result<RagSyncResponse> syncProduct(@PathVariable Long productId) {
        PermissionUtils.requireAdmin();

        // Controller 只触发业务服务，不再直接处理外部 RAG 调用细节。
        RagSyncResponse response = productRagSyncService.syncProduct(productId);

        return Result.success(response);
    }
    /**
     * 重试所有 PENDING / FAILED 的 RAG 文档。
     */
    @PostMapping("/retry")
    public Result<RagBatchSyncResponse> retryPendingAndFailed() {
        PermissionUtils.requireAdmin();

        RagBatchSyncResponse response = productRagSyncService.retryPendingAndFailed();

        return Result.success(response);
    }

    /**
     * 全量重建所有商品 RAG 文档并同步到 Qdrant。
     */
    @PostMapping("/rebuild-all-products")
    public Result<RagBatchSyncResponse> rebuildAllProducts() {
        PermissionUtils.requireAdmin();

        RagBatchSyncResponse response = productRagSyncService.rebuildAllProducts();

        return Result.success(response);
    }
}