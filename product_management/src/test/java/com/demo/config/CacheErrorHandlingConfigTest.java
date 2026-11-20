package com.demo.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.interceptor.CacheErrorHandler;

import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * 缓存错误处理配置测试。
 *
 * 这个测试验证一件事：
 * CacheErrorHandlingConfig 返回的 CacheErrorHandler
 * 必须就是 RedisCacheFallbackErrorHandler。
 *
 * 为什么要测这个：
 * RedisCacheFallbackErrorHandler 本身存在，不代表 Spring Cache 会使用它。
 * 我们需要一个配置类把它明确注册给 Spring Cache。
 */
class CacheErrorHandlingConfigTest {

    /**
     * 测试配置类是否返回指定的缓存错误处理器。
     *
     * 这里不启动完整 Spring 容器。
     * 直接 new 配置类，可以让测试更快、更稳定。
     */
    @Test
    void shouldUseRedisCacheFallbackErrorHandler() {
        // 准备我们自己的缓存错误处理器。
        RedisCacheFallbackErrorHandler fallbackErrorHandler =
                new RedisCacheFallbackErrorHandler(new RedisCacheAvailability());
        // 创建配置类
        CacheErrorHandlingConfig config =
                new CacheErrorHandlingConfig(fallbackErrorHandler);

        // 调用配置类提供给 Spring Cache 的 errorHandler 方法。
        CacheErrorHandler actualErrorHandler = config.errorHandler();

        // 断言：
        // Spring Cache 最终拿到的错误处理器，必须就是我们自定义的这个对象。
        assertSame(fallbackErrorHandler, actualErrorHandler);
    }
}
