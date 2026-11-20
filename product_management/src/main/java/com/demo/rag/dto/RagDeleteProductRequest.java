package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * RAG 商品删除请求。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagDeleteProductRequest {

    /**
     * 要从 Qdrant 删除的商品 ID。
     */
    private Long productId;
}