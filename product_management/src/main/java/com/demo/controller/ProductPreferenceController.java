package com.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.Result;
import com.demo.dto.PreferenceItem;
import com.demo.service.ProductPreferenceService;
import com.demo.utils.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 商品偏好接口：浏览历史 + 想要/收藏/点赞。
 * 用户 id 由登录拦截器解析 JWT 后放入 UserContext。
 */
@RestController
@RequestMapping("/preference")
public class ProductPreferenceController {

    private final ProductPreferenceService preferenceService;

    public ProductPreferenceController(ProductPreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @PostMapping("/browse/{productId}")
    public Result<String> recordBrowse(@PathVariable Long productId) {
        preferenceService.recordBrowse(UserContext.getUserId(), productId);
        return Result.success("已记录浏览");
    }

    @GetMapping("/browse/page")
    public Result<Page<PreferenceItem>> pageBrowse(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(preferenceService.pageBrowse(UserContext.getUserId(), pageNum, pageSize));
    }

    @GetMapping("/interaction/status/{productId}")
    public Result<Map<String, Boolean>> status(@PathVariable Long productId) {
        return Result.success(preferenceService.status(UserContext.getUserId(), productId));
    }

    @PostMapping("/interaction/{productId}/{type}")
    public Result<Map<String, Object>> toggle(@PathVariable Long productId, @PathVariable String type) {
        return Result.success(preferenceService.toggle(UserContext.getUserId(), productId, type));
    }

    @DeleteMapping("/interaction/{productId}/{type}")
    public Result<String> remove(@PathVariable Long productId, @PathVariable String type) {
        preferenceService.remove(UserContext.getUserId(), productId, type);
        return Result.success("已取消");
    }

    @GetMapping("/interaction/page")
    public Result<Page<PreferenceItem>> pageInteractions(
            @RequestParam String type,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(preferenceService.pageInteractions(UserContext.getUserId(), type, pageNum, pageSize));
    }
}
