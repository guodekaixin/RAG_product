package com.demo.rag.dto;

import lombok.Data;

import java.util.List;

/**
 * Spring Boot 对外返回的 RAG 商品搜索响应。
 */
@Data
public class RagProductSearchResponse {

    /**
     * 搜索是否成功。
     */
    private Boolean success;

    /**
     * 提示信息。
     */
    private String message;

    /**
     * 原始搜索词。
     */
    private String query;

    /**
     * 本次使用的最低相似度阈值。
     */
    private Double minScore;

    /**
     * 组装后的商品结果。
     */
    private List<RagProductSearchItem> items;
}