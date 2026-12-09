package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * RAG 生成请求 DTO。
 *
 * 作用：
 * 1. Spring Boot 调用 FastAPI /api/rag/answer 时使用
 * 2. 字段名要和 FastAPI 的请求模型保持一致：query/roleCode/topK/minScore
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagAnswerRequest {

    /**
     * 用户输入的自然语言问题。
     */
    private String query;

    /**
     * 当前用户角色，由 Spring Boot 从 UserContext 获取，用于可见性过滤。
     */
    private String roleCode;

    /**
     * 最多召回多少条商品作为上下文。
     */
    private Integer topK;

    /**
     * 最低相似度阈值。
     */
    private Double minScore;

    /** 多轮对话历史（可选） */
    private List<RagChatMessage> history;
}
