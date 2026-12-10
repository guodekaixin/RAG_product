package com.demo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConversationVO {

    private Long peerId;

    private String peerName;

    private String lastContent;

    private LocalDateTime lastTime;

    private Long unread;
}
