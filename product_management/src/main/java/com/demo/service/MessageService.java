package com.demo.service;

import com.demo.vo.ConversationVO;
import com.demo.vo.MessageVO;

import java.util.List;

public interface MessageService {

    void send(Long fromUserId, Long toUserId, String content);

    List<ConversationVO> conversations(Long userId);

    List<MessageVO> pageWith(Long userId, Long peerId);

    void markRead(Long userId, Long peerId);

    Long unreadCount(Long userId);

    List<java.util.Map<String, Object>> users(Long userId);

    java.util.Map<String, Object> openSession(Long userId, Long productId);
}
