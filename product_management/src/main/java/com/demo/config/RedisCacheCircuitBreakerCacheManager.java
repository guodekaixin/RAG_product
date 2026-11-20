package com.demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.support.NoOpCache;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 带 Redis 断路器的 CacheManager。
 *
 * 它包装真正的 RedisCacheManager，在每次 Spring Cache 获取缓存对象时做一次判断：
 *
 * 1. Redis 当前允许使用：
 *    返回真实 Redis cache，缓存读写照常发生。
 *
 * 2. Redis 当前处于不可用冷却期：
 *    返回 NoOpCache。
 *    NoOpCache 不保存数据、不连接 Redis，也不会抛 Redis 连接异常。
 *
 * 这样做的效果：
 * Redis 未启动时，业务方法仍然会执行数据库查询；
 * 同时后续请求不会反复等待 Redis 连接超时。
 */
public class RedisCacheCircuitBreakerCacheManager implements CacheManager {

    private static final Logger log = LoggerFactory.getLogger(RedisCacheCircuitBreakerCacheManager.class);

    private final CacheManager delegate;
    private final RedisCacheAvailability redisCacheAvailability;
    private final Map<String, Cache> noOpCaches = new ConcurrentHashMap<>();

    public RedisCacheCircuitBreakerCacheManager(CacheManager delegate,
                                                RedisCacheAvailability redisCacheAvailability) {
        this.delegate = delegate;
        this.redisCacheAvailability = redisCacheAvailability;
    }

    /**
     * Spring Cache 每次处理 @Cacheable / @CacheEvict 都会通过这里获取 Cache。
     *
     * 这是整个门控方案的关键入口：
     * Redis 可用时不改变原行为；
     * Redis 不可用时返回空操作缓存，从而直接跳过 Redis 网络调用。
     */
    @Override
    public Cache getCache(String name) {
        if (redisCacheAvailability.canUseRedisCache()) {
            return delegate.getCache(name);
        }

        log.warn("Redis cache skipped because Redis is unavailable. cache={}", name);
        return noOpCaches.computeIfAbsent(name, NoOpCache::new);
    }

    /**
     * 缓存名称仍然交给原 CacheManager 返回。
     *
     * 这样启动日志、缓存名称配置、已有测试都能继续看到原来的缓存空间：
     * categoryList、productDetail、productPage。
     */
    @Override
    public Collection<String> getCacheNames() {
        return delegate.getCacheNames();
    }
}
