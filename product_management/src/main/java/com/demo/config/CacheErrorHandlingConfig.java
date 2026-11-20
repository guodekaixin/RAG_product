package com.demo.config;

import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Cache 错误处理配置。
 *
 * 作用：
 * 把 RedisCacheFallbackErrorHandler 注册为 Spring Cache 的全局错误处理器。
 *
 * 为什么需要这个类：
 * 1. RedisCacheFallbackErrorHandler 加了 @Component，只能说明它是一个 Spring Bean。
 * 2. Spring Cache 不一定会自动把这个 Bean 当作缓存错误处理器。
 * 3. 实现 CachingConfigurer 后，Spring Cache 会调用 errorHandler() 方法，
 *    由这里明确指定缓存异常应该交给谁处理。
 *
 * 这一步解决的问题：
 * Redis 没启动时，@Cacheable / @CacheEvict 的 Redis 异常不会继续抛到 Controller。
 */
@Configuration
public class CacheErrorHandlingConfig implements CachingConfigurer {

    private final RedisCacheFallbackErrorHandler fallbackErrorHandler;

    /**
     * 构造方法。
     *
     * @param fallbackErrorHandler 自定义 Redis 缓存降级错误处理器
     *
     * 上下承接：
     * RedisCacheFallbackErrorHandler 负责具体处理异常。
     * CacheErrorHandlingConfig 负责把它接入 Spring Cache。
     */
    public CacheErrorHandlingConfig(RedisCacheFallbackErrorHandler fallbackErrorHandler) {
        this.fallbackErrorHandler = fallbackErrorHandler;
    }

    /**
     * 指定 Spring Cache 的全局错误处理器。
     *
     * Spring Cache 在执行以下操作出错时，会调用这个处理器：
     * 1. 读取缓存：@Cacheable 方法执行前查 Redis。
     * 2. 写入缓存：@Cacheable 方法执行后写 Redis。
     * 3. 删除缓存：@CacheEvict 删除指定 key。
     * 4. 清空缓存：@CacheEvict(allEntries = true) 清空缓存空间。
     *
     * 返回 RedisCacheFallbackErrorHandler 的效果：
     * Redis 出错时只记录 warn 日志，不阻断业务方法。
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return fallbackErrorHandler;
    }
}