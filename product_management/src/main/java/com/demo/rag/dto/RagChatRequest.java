package com.demo.rag.dto;

import lombok.Data;

import java.util.List;

/**
 * 多轮对话问答请求（Java 对外接口用）。
 * roleCode 由后端从 UserContext 取，前端不传。
 */
@Data
public class RagChatRequest {

    private String query;

    private Integer topK;

    private Double minScore;

    private List<RagChatMessage> history;
}
