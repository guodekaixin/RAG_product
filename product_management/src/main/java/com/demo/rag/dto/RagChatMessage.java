package com.demo.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 多轮对话中的一条消息（user / assistant）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagChatMessage {

    /** 角色：user 或 assistant */
    private String role;

    /** 内容 */
    private String content;
}
