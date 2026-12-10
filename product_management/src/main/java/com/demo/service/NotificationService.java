package com.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.entity.Notification;

public interface NotificationService {

    void create(Long userId, String title, String content);

    Page<Notification> page(Long userId, long pageNum, long pageSize);

    Long unreadCount(Long userId);

    void markRead(Long userId, Long id);

    void markAllRead(Long userId);
}
