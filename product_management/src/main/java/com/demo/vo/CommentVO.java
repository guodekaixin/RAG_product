package com.demo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {

    private Long id;

    private Long productId;

    private Long userId;

    private String userName;

    private String content;

    private Integer rating;

    private Long parentId;

    private Integer likeCount;

    private LocalDateTime createTime;
}
