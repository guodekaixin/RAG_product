package com.demo.rag;

/**
 * RAG 同步状态常量
 *
 * 作用：
 * 1. 避免在代码里到处手写 "PENDING"、"SUCCESS"、"FAILED"
 * 2. 后续统一维护同步状态取值
 */
public final class RagSyncStatus {

    private RagSyncStatus() {
    }

    public static final String PENDING = "PENDING";

    public static final String SUCCESS = "SUCCESS";

    public static final String FAILED = "FAILED";
}