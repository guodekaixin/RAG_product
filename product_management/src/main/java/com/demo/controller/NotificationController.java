package com.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.Result;
import com.demo.entity.Notification;
import com.demo.service.NotificationService;
import com.demo.utils.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/notification")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/page")
    public Result<Page<Notification>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(notificationService.page(UserContext.getUserId(), pageNum, pageSize));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount() {
        return Result.success(Map.of("count", notificationService.unreadCount(UserContext.getUserId())));
    }

    @PutMapping("/read/{id}")
    public Result<String> read(@PathVariable Long id) {
        notificationService.markRead(UserContext.getUserId(), id);
        return Result.success("已读");
    }

    @PutMapping("/read-all")
    public Result<String> readAll() {
        notificationService.markAllRead(UserContext.getUserId());
        return Result.success("全部已读");
    }
}
