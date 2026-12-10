package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.entity.Notification;
import com.demo.mapper.NotificationMapper;
import com.demo.service.NotificationService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Override
    public void create(Long userId, String title, String content) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setIsRead(0);
        n.setCreateTime(LocalDateTime.now());
        n.setDeleted(0);
        notificationMapper.insert(n);
    }

    @Override
    public Page<Notification> page(Long userId, long pageNum, long pageSize) {
        Page<Notification> page = new Page<>(pageNum, pageSize);
        notificationMapper.selectPage(page, new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getDeleted, 0)
                .orderByDesc(Notification::getCreateTime));
        return page;
    }

    @Override
    public Long unreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .eq(Notification::getDeleted, 0));
    }

    @Override
    public void markRead(Long userId, Long id) {
        notificationMapper.update(null, new UpdateWrapper<Notification>()
                .eq("id", id).eq("user_id", userId).set("is_read", 1));
    }

    @Override
    public void markAllRead(Long userId) {
        notificationMapper.update(null, new UpdateWrapper<Notification>()
                .eq("user_id", userId).eq("is_read", 0).set("is_read", 1));
    }
}
