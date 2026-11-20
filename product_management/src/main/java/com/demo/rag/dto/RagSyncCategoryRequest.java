package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分类同步请求对象
 *
 * 作用：
 * 1. 分类名称或状态变化后，通知外部 RAG 服务
 * 2. RAG 服务后续可以据此批量刷新该分类下的商品向量
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagSyncCategoryRequest {

    /**
     * 分类 ID
     */
    private Long categoryId;
}