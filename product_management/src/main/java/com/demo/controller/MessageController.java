package com.demo.controller;

import com.demo.common.Result;
import com.demo.service.MessageService;
import com.demo.utils.UserContext;
import com.demo.vo.ConversationVO;
import com.demo.vo.MessageVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/message")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping
    public Result<String> send(@RequestBody Map<String, Object> body) {
        Long toUserId = Long.valueOf(String.valueOf(body.get("toUserId")));
        String content = (String) body.get("content");
        messageService.send(UserContext.getUserId(), toUserId, content);
        return Result.success("已发送");
    }

    @GetMapping("/conversations")
    public Result<List<ConversationVO>> conversations() {
        return Result.success(messageService.conversations(UserContext.getUserId()));
    }

    @GetMapping("/page")
    public Result<List<MessageVO>> page(@RequestParam Long peerId) {
        return Result.success(messageService.pageWith(UserContext.getUserId(), peerId));
    }

    @PutMapping("/read/{peerId}")
    public Result<String> read(@PathVariable Long peerId) {
        messageService.markRead(UserContext.getUserId(), peerId);
        return Result.success("已读");
    }

    @GetMapping("/users")
    public Result<List<Map<String, Object>>> users() {
        return Result.success(messageService.users(UserContext.getUserId()));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount() {
        return Result.success(Map.of("count", messageService.unreadCount(UserContext.getUserId())));
    }

    @PostMapping("/session/open")
    public Result<Map<String, Object>> openSession(@RequestBody Map<String, Object> body) {
        Long productId = Long.valueOf(String.valueOf(body.get("productId")));
        return Result.success(messageService.openSession(UserContext.getUserId(), productId));
    }
}
