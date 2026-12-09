package com.demo.rag;

import com.demo.config.properties.RagProperties;
import com.demo.entity.ProductRagDoc;
import com.demo.service.ProductRagDocService;
import com.demo.service.ProductRagSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * RAG 定时补偿任务。
 *
 * 作用：
 * 1. 周期性扫描 product_rag_doc 中 PENDING/FAILED 的文档
 * 2. 自动重试同步到 Qdrant，替代手动 /debug/rag/retry
 * 3. RAG 未启用或无待补偿数据时直接跳过，避免空转
 */
@Component
public class RagSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(RagSyncScheduler.class);

    private final ProductRagSyncService productRagSyncService;
    private final ProductRagDocService productRagDocService;
    private final RagProperties ragProperties;

    public RagSyncScheduler(ProductRagSyncService productRagSyncService,
                            ProductRagDocService productRagDocService,
                            RagProperties ragProperties) {
        this.productRagSyncService = productRagSyncService;
        this.productRagDocService = productRagDocService;
        this.ragProperties = ragProperties;
    }

    @Scheduled(
            fixedDelayString = "${rag.retry-interval-ms:60000}",
            initialDelayString = "${rag.retry-initial-delay-ms:30000}"
    )
    public void retryPendingAndFailed() {
        if (!ragProperties.isEnabled()) {
            return;
        }
        try {
            List<ProductRagDoc> retryable = productRagDocService.listRetryableDocs();
            if (retryable.isEmpty()) {
                return;
            }
            log.info("RAG 定时补偿：发现 {} 条待重试文档，开始同步", retryable.size());
            productRagSyncService.retryPendingAndFailed();
        } catch (Exception e) {
            log.warn("RAG 定时补偿异常", e);
        }
    }
}
