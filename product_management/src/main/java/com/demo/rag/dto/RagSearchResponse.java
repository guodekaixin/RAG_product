package com.demo.rag.dto;

import lombok.Data;

import java.util.List;

/**
 * RAG 语义搜索响应 DTO。
 */
@Data
public class RagSearchResponse {

    /**
     * FastAPI 是否成功执行搜索。
     */
    private Boolean success;

    /**
     * 搜索结果提示，例如：找到 2 条相关商品。
     */
    private String message;

    /**
     * 原始搜索词。
     */
    private String query;

    /**
     * 本次搜索使用的最低相似度阈值。
     */
    private Double minScore;

    /**
     * 搜索结果列表。
     */
    private List<RagSearchItem> items;
}