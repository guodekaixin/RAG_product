package com.demo.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCache;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Redis 缓存降级错误处理器测试。
 *
 * 这个测试文件只测试一件事：
 * Redis 缓存操作失败时，异常不能继续向上抛。
 *
 * 为什么这件事重要：
 * 查询商品、查询分类这类方法上用了 @Cacheable。
 * Spring 执行这些方法前，会先尝试从 Redis 读取缓存。
 * 如果 Redis 没启动，读取缓存会失败。
 *
 * 如果失败异常继续抛出：
 * Controller 会收到异常，接口可能返回 500。
 *
 * 如果失败异常被这里处理掉：
 * Spring 会继续执行原始业务方法，也就是继续查 MySQL。
 */
class RedisCacheFallbackErrorHandlerTest {

    /**
     * 测试缓存读取失败时，不抛异常。
     *
     * 对应真实场景：
     * @Cacheable 查询 Redis 缓存失败。
     *
     * 期望效果：
     * 不影响后续数据库查询。
     */
    @Test
    void shouldIgnoreCacheGetError() {
        RedisCacheAvailability availability = testAvailability();
        RedisCacheFallbackErrorHandler handler = new RedisCacheFallbackErrorHandler(availability);

        Cache cache = new ConcurrentMapCache("productDetail");

        RuntimeException redisException = new RuntimeException("Redis is unavailable");

        assertDoesNotThrow(() ->
                handler.handleCacheGetError(redisException, cache, 1001L)
        );
        assertFalse(availability.canUseRedisCache());
    }

    /**
     * 测试缓存写入失败时，不抛异常。
     *
     * 对应真实场景：
     * 数据库查询已经成功，Spring 准备把查询结果写入 Redis。
     * 但 Redis 没启动，写缓存失败。
     *
     * 期望效果：
     * 查询结果仍然正常返回给前端。
     */
    @Test
    void shouldIgnoreCachePutError() {
        RedisCacheAvailability availability = testAvailability();
        RedisCacheFallbackErrorHandler handler = new RedisCacheFallbackErrorHandler(availability);

        Cache cache = new ConcurrentMapCache("productDetail");

        RuntimeException redisException = new RuntimeException("Redis is unavailable");

        assertDoesNotThrow(() ->
                handler.handleCachePutError(redisException, cache, 1001L, "database-result")
        );
        assertFalse(availability.canUseRedisCache());
    }

    /**
     * 测试缓存删除失败时，不抛异常。
     *
     * 对应真实场景：
     * 新增、修改、删除商品后，@CacheEvict 要删除 Redis 缓存。
     * 如果 Redis 没启动，删除缓存失败。
     *
     * 期望效果：
     * 商品新增、修改、删除本身不能因为缓存删除失败而返回 500。
     *
     * 注意：
     * Redis 没启动时本来就没有可用缓存，所以删除失败可以忽略。
     */
    @Test
    void shouldIgnoreCacheEvictError() {
        RedisCacheAvailability availability = testAvailability();
        RedisCacheFallbackErrorHandler handler = new RedisCacheFallbackErrorHandler(availability);

        Cache cache = new ConcurrentMapCache("productPage");

        RuntimeException redisException = new RuntimeException("Redis is unavailable");

        assertDoesNotThrow(() ->
                handler.handleCacheEvictError(redisException, cache, "page:1:size:10")
        );
        assertFalse(availability.canUseRedisCache());
    }

    /**
     * 测试缓存清空失败时，不抛异常。
     *
     * 对应真实场景：
     * 商品或分类变更后，@CacheEvict(allEntries = true) 会清空分页缓存。
     *
     * 期望效果：
     * 即使 Redis 不可用，也不影响正常数据库写操作。
     */
    @Test
    void shouldIgnoreCacheClearError() {
        RedisCacheAvailability availability = testAvailability();
        RedisCacheFallbackErrorHandler handler = new RedisCacheFallbackErrorHandler(availability);

        Cache cache = new ConcurrentMapCache("productPage");

        RuntimeException redisException = new RuntimeException("Redis is unavailable");

        assertDoesNotThrow(() ->
                handler.handleCacheClearError(redisException, cache)
        );
        assertFalse(availability.canUseRedisCache());
    }

    private RedisCacheAvailability testAvailability() {
        return new RedisCacheAvailability(
                Duration.ofSeconds(30),
                () -> Instant.parse("2026-06-03T10:00:00Z")
        );
    }
}
