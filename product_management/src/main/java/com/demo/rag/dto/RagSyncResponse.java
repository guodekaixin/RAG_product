package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * RAG 同步响应对象
 *
 * 作用：
 * 1. 统一表示调用外部 RAG 服务后的结果
 * 2. 不管调用成功还是失败，都用这个对象返回
 * 3. 避免外部 RAG 服务异常直接影响商品主业务流程
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagSyncResponse {

    /**
     * 是否同步成功
     */
    private Boolean success;

    /**
     * 响应消息
     * 成功时可以是 "success"
     * 失败时可以是错误原因
     */
    private String message;

    /**
     * Qdrant 中的 point id
     * 当前阶段可以为空，后续 RAG 服务真正接入 Qdrant 后再返回
     */
    private String qdrantPointId;

    /**
     * embedding 模型名称
     * 当前阶段可以为空，后续用于记录同步所使用的模型
     */
    private String embeddingModel;

    /**
     * 构造成功响应
     */
    public static RagSyncResponse success(String message, String qdrantPointId, String embeddingModel) {
        return new RagSyncResponse(true, message, qdrantPointId, embeddingModel);
    }

    /**
     * 构造失败响应
     */
    public static RagSyncResponse failed(String message) {
        return new RagSyncResponse(false, message, null, null);
    }
}