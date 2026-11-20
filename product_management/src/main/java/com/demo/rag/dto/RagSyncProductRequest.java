package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品同步请求对象
 *
 * 作用：
 * 1. Spring Boot 调用外部 RAG 服务同步单个商品时使用
 * 2. 告诉 RAG 服务：需要处理哪一个商品
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagSyncProductRequest {

    /**
     * 商品 ID
     */
    private Long productId;
}