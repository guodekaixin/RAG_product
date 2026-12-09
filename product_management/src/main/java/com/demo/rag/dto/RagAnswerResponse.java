package com.demo.rag.dto;

import lombok.Data;

import java.util.List;

/**
 * RAG 生成响应 DTO。
 *
 * 作用：
 * 1. 承载 FastAPI /api/rag/answer 的返回结果
 * 2. 包含自然语言答案和引用的商品来源
 */
@Data
public class RagAnswerResponse {

    /**
     * 是否成功生成答案。
     */
    private Boolean success;

    /**
     * 结果提示，例如：生成成功 / LLM 服务不可用。
     */
    private String message;

    /**
     * 原始问题。
     */
    private String query;

    /**
     * LLM 生成的中文答案。
     */
    private String answer;

    /**
     * 答案引用的商品来源列表。
     */
    private List<RagAnswerSource> sources;
}
