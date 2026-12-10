package com.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.Result;
import com.demo.service.DynamicService;
import com.demo.utils.UserContext;
import com.demo.vo.DynamicCommentVO;
import com.demo.vo.DynamicPostVO;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 社区动态：帖子 / 点赞 / 评论。
 */
@RestController
@RequestMapping("/dynamic")
public class DynamicController {

    private final DynamicService dynamicService;

    public DynamicController(DynamicService dynamicService) {
        this.dynamicService = dynamicService;
    }

    @PostMapping
    public Result<String> create(@RequestBody Map<String, Object> body) {
        String content = (String) body.get("content");
        String images = body.get("images") == null ? null : String.valueOf(body.get("images"));
        String videoUrl = body.get("videoUrl") == null ? null : String.valueOf(body.get("videoUrl"));
        dynamicService.createPost(UserContext.getUserId(), content, images, videoUrl);
        return Result.success("发布成功");
    }

    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String content = (String) body.get("content");
        String images = body.get("images") == null ? null : String.valueOf(body.get("images"));
        String videoUrl = body.get("videoUrl") == null ? null : String.valueOf(body.get("videoUrl"));
        dynamicService.updatePost(UserContext.getUserId(), UserContext.getRoleCode(), id, content, images, videoUrl);
        return Result.success("已更新");
    }

    @GetMapping("/my/page")
    public Result<Page<DynamicPostVO>> myPage(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(dynamicService.pageMyPosts(UserContext.getUserId(), pageNum, pageSize));
    }

    @GetMapping("/page")
    public Result<Page<DynamicPostVO>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(dynamicService.pagePosts(UserContext.getUserId(), pageNum, pageSize));
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        dynamicService.deletePost(UserContext.getUserId(), UserContext.getRoleCode(), id);
        return Result.success("已删除");
    }

    @PostMapping("/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        return Result.success(dynamicService.toggleLike(UserContext.getUserId(), id));
    }

    @GetMapping("/{id}/comments")
    public Result<Page<DynamicCommentVO>> comments(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(dynamicService.pageComments(id, pageNum, pageSize));
    }

    @PostMapping("/{id}/comment")
    public Result<String> addComment(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        dynamicService.addComment(UserContext.getUserId(), id, (String) body.get("content"));
        return Result.success("评论成功");
    }
}
