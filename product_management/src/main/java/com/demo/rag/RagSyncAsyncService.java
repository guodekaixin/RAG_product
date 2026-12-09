package com.demo.rag;

import com.demo.service.ProductRagSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * RAG 异步同步服务。
 *
 * 作用：
 * 1. 把商品/分类变更触发的 RAG 同步放到后台线程池执行
 * 2. 商品保存/修改不必等待 RAG 调用完成，主流程只以 MySQL 写入成功为准
 * 3. 任何异常只记日志，不影响主业务
 */
@Service
public class RagSyncAsyncService {

    private static final Logger log = LoggerFactory.getLogger(RagSyncAsyncService.class);

    private final ProductRagSyncService productRagSyncService;

    public RagSyncAsyncService(ProductRagSyncService productRagSyncService) {
        this.productRagSyncService = productRagSyncService;
    }

    /**
     * 异步同步单个商品。
     */
    @Async("ragSyncExecutor")
    public void syncProductAsync(Long productId) {
        try {
            productRagSyncService.syncProduct(productId);
        } catch (Exception e) {
            log.warn("异步同步商品 RAG 异常，productId={}", productId, e);
        }
    }

    /**
     * 异步同步一批商品（如分类变更后）。
     */
    @Async("ragSyncExecutor")
    public void syncProductsAsync(List<Long> productIds) {
        for (Long productId : productIds) {
            try {
                productRagSyncService.syncProduct(productId);
            } catch (Exception e) {
                log.warn("异步同步商品 RAG 异常，productId={}", productId, e);
            }
        }
    }
}
