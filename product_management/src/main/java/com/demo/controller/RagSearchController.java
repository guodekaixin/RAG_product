package com.demo.controller;

import com.demo.common.Result;
import com.demo.rag.dto.RagAnswerResponse;
import com.demo.rag.dto.RagProductSearchResponse;
import com.demo.service.ProductRagSearchService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * RAG 语义搜索控制器。
 */
@RestController
public class RagSearchController {

    private final ProductRagSearchService productRagSearchService;

    public RagSearchController(ProductRagSearchService productRagSearchService) {
        this.productRagSearchService = productRagSearchService;
    }

    @GetMapping("/rag/search")
    public Result<RagProductSearchResponse> searchProducts(
            @RequestParam @NotBlank(message = "搜索关键词不能为空") String query,
            @RequestParam(defaultValue = "5") Integer topK,
            @RequestParam(defaultValue = "0.4") Double minScore) {

        RagProductSearchResponse response = productRagSearchService.searchProducts(
                query,
                topK,
                minScore
        );

        return Result.success(response);
    }

    @GetMapping("/rag/answer")
    public Result<RagAnswerResponse> answerProduct(
            @RequestParam @NotBlank(message = "搜索关键词不能为空") String query,
            @RequestParam(defaultValue = "5") Integer topK,
            @RequestParam(defaultValue = "0.3") Double minScore) {

        RagAnswerResponse response = productRagSearchService.answerProduct(query, topK, minScore);

        return Result.success(response);
    }
}