package com.demo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DynamicPostVO {

    private Long id;

    private Long userId;

    private String userName;

    private String content;

    private String images;

    private String videoUrl;

    private Integer likeCount;

    private Integer commentCount;

    private Boolean liked;

    private LocalDateTime createTime;
}
