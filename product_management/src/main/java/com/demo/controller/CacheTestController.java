package com.demo.controller;

import com.demo.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 缓存测试控制器
 * 用于测试缓存功能是否正常工作
 */
@RestController
@RequestMapping("/api/cache")
public class CacheTestController {

    @Autowired
    private CacheManager cacheManager;

    /**
     * 获取缓存状态信息
     *
     * @return 缓存状态信息
     */
    @GetMapping("/status")
    public Result<Map<String, Object>> getCacheStatus() {
        Map<String, Object> status = new HashMap<>();
        
        // 检查缓存管理器类型
        status.put("cacheManagerType", cacheManager.getClass().getSimpleName());
        
        // 检查是否有 Redis 缓存
        boolean hasRedisCache = cacheManager.getClass().getName().contains("redis");
        status.put("isRedisCache", hasRedisCache);
        
        // 检查缓存名称
        status.put("cacheNames", cacheManager.getCacheNames());
        
        return Result.success(status);
    }
    
    /**
     * 获取简化的缓存状态信息（无需认证）
     *
     * @return 缓存状态信息
     */
    @GetMapping("/simple-status")
    public Map<String, Object> getSimpleCacheStatus() {
        Map<String, Object> status = new HashMap<>();
        
        // 检查缓存管理器类型
        status.put("cacheManagerType", cacheManager.getClass().getSimpleName());
        
        // 检查是否有 Redis 缓存
        boolean hasRedisCache = cacheManager.getClass().getName().contains("redis");
        status.put("isRedisCache", hasRedisCache);
        
        // 检查缓存名称
        status.put("cacheNames", cacheManager.getCacheNames());
        
        return status;
    }
}