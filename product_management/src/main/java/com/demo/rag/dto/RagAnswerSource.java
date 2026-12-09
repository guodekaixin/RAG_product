package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * RAG 生成答案引用的商品来源。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagAnswerSource {

    /**
     * 被引用的商品 ID。
     */
    private Long productId;

    /**
     * 该商品在检索阶段的相似度分数。
     */
    private Double score;
}
