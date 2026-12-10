package com.demo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DynamicCommentVO {

    private Long id;

    private Long postId;

    private Long userId;

    private String userName;

    private String content;

    private LocalDateTime createTime;
}
