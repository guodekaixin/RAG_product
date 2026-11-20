package com.demo.rag.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * RAG 批量同步结果。
 */
@Data
public class RagBatchSyncResponse {

    /**
     * 本次尝试同步的商品数量。
     */
    private int total;

    /**
     * 同步成功数量。
     */
    private int successCount;

    /**
     * 同步失败数量。
     */
    private int failedCount;

    /**
     * 失败的商品 ID。
     */
    private List<Long> failedProductIds = new ArrayList<>();

    /**
     * 记录某个商品同步成功。
     */
    public void addSuccess() {
        total++;
        successCount++;
    }

    /**
     * 记录某个商品同步失败。
     */
    public void addFailed(Long productId) {
        total++;
        failedCount++;
        failedProductIds.add(productId);
    }
}