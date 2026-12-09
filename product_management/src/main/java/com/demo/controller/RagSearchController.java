package com.demo.controller;

import com.demo.common.Result;
import com.demo.rag.dto.RagAnswerResponse;
import com.demo.rag.dto.RagChatRequest;
import com.demo.rag.dto.RagProductSearchResponse;
import com.demo.service.ProductRagSearchService;
import com.demo.utils.UserContext;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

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
            @RequestParam(defaultValue = "0.4") Double minScore,
            @RequestParam(defaultValue = "false") Boolean hybrid) {

        RagProductSearchResponse response = productRagSearchService.searchProducts(
                query,
                topK,
                minScore,
                hybrid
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

    /**
     * 流式生成（SSE）：把 FastAPI 的 text/event-stream 原样透传给前端。
     */
    @GetMapping(value = "/rag/answer/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public StreamingResponseBody answerStream(
            @RequestParam @NotBlank(message = "搜索关键词不能为空") String query,
            @RequestParam(defaultValue = "5") Integer topK,
            @RequestParam(defaultValue = "0.3") Double minScore,
            HttpServletResponse response) {

        // 明确声明 SSE 内容类型，浏览器 EventSource 依赖它
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");

        String roleCode = UserContext.getRoleCode();

        return outputStream -> {
            InputStream input = productRagSearchService.streamAnswer(query, roleCode, topK, minScore);
            if (input == null) {
                outputStream.write("event: error\ndata: \"RAG 服务不可用\"\n\n".getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
                return;
            }
            try (InputStream in = input) {
                byte[] buffer = new byte[1024];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, n);
                    outputStream.flush();
                }
            }
        };
    }

    /**
     * 多轮问答（非流式）：请求体带 history。
     */
    @PostMapping("/rag/answer")
    public Result<RagAnswerResponse> answerProductPost(@RequestBody RagChatRequest request) {
        RagAnswerResponse response = productRagSearchService.answerProduct(
                request.getQuery(), request.getTopK(), request.getMinScore(), request.getHistory());
        return Result.success(response);
    }

    /**
     * 多轮流式生成（SSE）：请求体带 history，POST 到 FastAPI。
     */
    @PostMapping(value = "/rag/answer/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public StreamingResponseBody answerStreamPost(@RequestBody RagChatRequest request,
                                                  HttpServletResponse response) {
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");

        String roleCode = UserContext.getRoleCode();

        return outputStream -> {
            InputStream input = productRagSearchService.streamAnswerPost(
                    request.getQuery(), roleCode, request.getTopK(), request.getMinScore(), request.getHistory());
            if (input == null) {
                outputStream.write("event: error\ndata: \"RAG 服务不可用\"\n\n".getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
                return;
            }
            try (InputStream in = input) {
                byte[] buffer = new byte[1024];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, n);
                    outputStream.flush();
                }
            }
        };
    }
}