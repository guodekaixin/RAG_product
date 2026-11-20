package com.demo.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.support.NoOpCache;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Redis 缓存断路器 CacheManager 测试。
 *
 * 测试目标：
 * 1. Redis 状态正常时，继续把缓存操作交给原来的 RedisCacheManager。
 * 2. Redis 进入不可用冷却期时，返回 Spring 提供的 NoOpCache。
 *
 * NoOpCache 的含义：
 * 它是“空操作缓存”，不会保存数据，也不会连接 Redis。
 * @Cacheable 拿不到缓存值，就会继续执行业务方法，也就是继续查数据库。
 */
class RedisCacheCircuitBreakerCacheManagerTest {

    @Test
    void shouldUseDelegateCacheWhenRedisIsAllowed() {
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                Instant::now
        );
        CountingCacheManager delegate = new CountingCacheManager();
        RedisCacheCircuitBreakerCacheManager cacheManager =
                new RedisCacheCircuitBreakerCacheManager(delegate, availability);

        Cache cache = cacheManager.getCache("productPage");

        assertSame(delegate.cache, cache);
        assertTrue(delegate.getCacheCount.get() > 0);
    }

    @Test
    void shouldReturnNoOpCacheDuringRedisCooldown() {
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                Instant::now
        );
        availability.markRedisUnavailable("connect failed");
        CountingCacheManager delegate = new CountingCacheManager();
        RedisCacheCircuitBreakerCacheManager cacheManager =
                new RedisCacheCircuitBreakerCacheManager(delegate, availability);

        Cache cache = cacheManager.getCache("productPage");

        assertInstanceOf(NoOpCache.class, cache);
    }

    @Test
    void shouldStillExposeDelegateCacheNames() {
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                Instant::now
        );
        CountingCacheManager delegate = new CountingCacheManager();
        RedisCacheCircuitBreakerCacheManager cacheManager =
                new RedisCacheCircuitBreakerCacheManager(delegate, availability);

        Collection<String> cacheNames = cacheManager.getCacheNames();

        assertSame(delegate.cacheNames, cacheNames);
    }

    static class CountingCacheManager implements CacheManager {

        private final Cache cache = new ConcurrentMapCache("productPage");
        private final Collection<String> cacheNames = List.of("productPage");
        private final AtomicInteger getCacheCount = new AtomicInteger();

        @Override
        public Cache getCache(String name) {
            getCacheCount.incrementAndGet();
            return cache;
        }

        @Override
        public Collection<String> getCacheNames() {
            return cacheNames;
        }
    }
}
