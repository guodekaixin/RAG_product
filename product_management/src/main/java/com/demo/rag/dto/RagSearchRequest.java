package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * RAG 语义搜索请求 DTO。
 *
 * 作用：
 * 1. Spring Boot 调用 FastAPI /api/rag/search 时使用
 * 2. 字段名要和 FastAPI 的 RagSearchRequest 保持一致
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagSearchRequest {

    /**
     * 用户输入的自然语言搜索词。
     */
    private String query;

    /**
     * 当前用户角色。
     * 由 Spring Boot 从 UserContext 中获取，不建议让前端直接传。
     */
    private String roleCode;

    /**
     * 最多返回多少条候选结果。
     */
    private Integer topK;

    /**
     * 最低相似度阈值。
     */
    private Double minScore;

    /**
     * 是否启用混合检索（向量 + 词法 RRF）。
     */
    private Boolean hybrid;
}