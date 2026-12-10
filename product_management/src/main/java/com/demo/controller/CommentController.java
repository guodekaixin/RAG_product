package com.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.Result;
import com.demo.service.CommentService;
import com.demo.utils.UserContext;
import com.demo.vo.CommentVO;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/comment")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    public Result<String> add(@RequestBody Map<String, Object> body) {
        Long productId = Long.valueOf(String.valueOf(body.get("productId")));
        String content = (String) body.get("content");
        Long parentId = body.get("parentId") == null ? 0L : Long.valueOf(String.valueOf(body.get("parentId")));
        Integer rating = body.get("rating") == null ? 5 : Integer.valueOf(String.valueOf(body.get("rating")));
        commentService.add(UserContext.getUserId(), productId, content, parentId, rating);
        return Result.success("评价成功");
    }

    @GetMapping("/product/{productId}")
    public Result<Page<CommentVO>> pageByProduct(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(commentService.pageByProduct(productId, pageNum, pageSize));
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        commentService.delete(UserContext.getUserId(), UserContext.getRoleCode(), id);
        return Result.success("评价已删除");
    }
}
