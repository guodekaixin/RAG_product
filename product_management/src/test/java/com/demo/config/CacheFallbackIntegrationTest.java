package com.demo.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.lang.Nullable;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Spring Cache 降级链路集成测试。
 *
 * 这个测试验证的不是 Redis 本身，而是验证：
 * 当 Spring Cache 执行 @Cacheable / @CacheEvict 时，
 * 如果底层缓存抛异常，业务方法是否还能继续执行。
 *
 * 这正好对应你的目标：
 * Redis 未开启时，缓存失败，但查询/修改等正常业务继续走数据库。
 */
@SpringJUnitConfig(classes = {
        CacheFallbackIntegrationTest.TestConfig.class,
        CacheErrorHandlingConfig.class,
        RedisCacheFallbackErrorHandler.class
})
class CacheFallbackIntegrationTest {

    @Autowired
    private QueryService queryService;

    @Autowired
    private FailingCacheManager failingCacheManager;

    @Autowired
    private RedisCacheAvailability redisCacheAvailability;

    @BeforeEach
    void resetTestState() {
        queryService.reset();
        failingCacheManager.reset();
        redisCacheAvailability.markRedisAvailable();
    }

    /**
     * 测试 @Cacheable 查询场景。
     *
     * 正常流程：
     * 1. Spring 先读取缓存。
     * 2. 缓存命中则直接返回。
     * 3. 缓存失败或未命中，则执行业务方法。
     *
     * 本测试模拟：
     * 读取缓存时抛异常，写缓存时也抛异常。
     *
     * 期望：
     * 查询方法仍然执行成功，结果正常返回。
     */
    @Test
    void shouldContinueQueryMethodWhenCacheGetAndPutFail() {
        String result = assertDoesNotThrow(() ->
                queryService.queryProductDetail(1001L)
        );

        assertEquals("database-result-1", result);
        assertEquals(1, queryService.queryCount());
    }

    /**
     * 测试 @CacheEvict 写操作场景。
     *
     * 正常流程：
     * 1. 业务方法先执行，例如修改商品。
     * 2. 方法成功后，Spring 清理缓存。
     *
     * 本测试模拟：
     * 清理缓存时抛异常。
     *
     * 期望：
     * 业务方法本身已经执行成功，缓存清理失败不能让接口变成 500。
     */
    @Test
    void shouldContinueWriteMethodWhenCacheClearFails() {
        assertDoesNotThrow(() ->
                queryService.updateProduct(1001L)
        );

        assertEquals(1, queryService.updateCount());
    }

    /**
     * 测试 Redis 第一次失败后，后续查询是否能直接跳过缓存。
     *
     * 这就是解决“Redis 没开时分页查询很慢”的关键：
     * 1. 第一次查询：仍然会尝试 Redis，失败后打开冷却期。
     * 2. 第二次查询：CacheManager 发现处于冷却期，返回 NoOpCache。
     * 3. NoOpCache 不连接 Redis，所以不会再次产生 Redis 超时等待。
     * 4. 业务方法仍然执行，所以数据继续从数据库返回。
     */
    @Test
    void shouldSkipFailingCacheAfterFirstRedisFailure() {
        assertEquals("database-result-1", queryService.queryProductDetail(1001L));
        assertEquals("database-result-2", queryService.queryProductDetail(1001L));

        assertEquals(2, queryService.queryCount());
        assertEquals(1, failingCacheManager.getCount());
    }

    /**
     * 测试专用 Spring 配置。
     *
     * 这里不加载完整 Spring Boot 项目，只加载缓存测试需要的最小 Bean。
     * 好处是测试快、稳定、不依赖 Redis 容器和 MySQL。
     */
    @Configuration
    @EnableCaching
    static class TestConfig {

        /**
         * 注册一个故意失败的 CacheManager。
         *
         * 它模拟 Redis 不可用时的表现：
         * 任何缓存 get/put/clear 操作都会抛 RuntimeException。
         */
        @Bean
        FailingCacheManager failingCacheManager() {
            return new FailingCacheManager();
        }

        @Bean
        @Primary
        CacheManager cacheManager(FailingCacheManager failingCacheManager,
                                  RedisCacheAvailability redisCacheAvailability) {
            return new RedisCacheCircuitBreakerCacheManager(
                    failingCacheManager,
                    redisCacheAvailability
            );
        }

        @Bean
        RedisCacheAvailability redisCacheAvailability() {
            return new RedisCacheAvailability(
                    Duration.ofSeconds(30),
                    () -> Instant.parse("2026-06-03T10:00:00Z")
            );
        }

        /**
         * 注册带 @Cacheable / @CacheEvict 的业务服务。
         *
         * 它模拟你的 ProductService / CategoryService。
         */
        @Bean
        QueryService queryService() {
            return new QueryService();
        }
    }

    /**
     * 测试用业务服务。
     *
     * 这个类模拟真实业务层：
     * queryProductDetail 模拟查询数据库。
     * updateProduct 模拟修改数据库。
     */
    public static class QueryService {

        private final AtomicInteger queryCount = new AtomicInteger();
        private final AtomicInteger updateCount = new AtomicInteger();

        @Cacheable(cacheNames = "productDetail", key = "#id")
        public String queryProductDetail(Long id) {
            int currentCount = queryCount.incrementAndGet();
            return "database-result-" + currentCount;
        }

        @CacheEvict(cacheNames = "productPage", allEntries = true)
        public void updateProduct(Long id) {
            updateCount.incrementAndGet();
        }

        int queryCount() {
            return queryCount.get();
        }

        int updateCount() {
            return updateCount.get();
        }

        void reset() {
            queryCount.set(0);
            updateCount.set(0);
        }
    }

    /**
     * 故意失败的 CacheManager。
     *
     * 作用：
     * Spring Cache 会通过它拿到 Cache 对象。
     * 我们返回 FailingCache，用它模拟 Redis 操作失败。
     */
    static class FailingCacheManager implements CacheManager {

        private final AtomicInteger getCount = new AtomicInteger();

        @Override
        public Cache getCache(String name) {
            getCount.incrementAndGet();
            return new FailingCache(name);
        }

        @Override
        public Collection<String> getCacheNames() {
            return List.of("productDetail", "productPage");
        }

        int getCount() {
            return getCount.get();
        }

        void reset() {
            getCount.set(0);
        }
    }

    /**
     * 故意失败的 Cache。
     *
     * 每个缓存操作都抛异常，模拟 Redis 未开启或连接失败。
     * 如果 CacheErrorHandlingConfig 没有正确接入，
     * 这些异常会直接导致测试失败。
     */
    static class FailingCache implements Cache {

        private final String name;

        FailingCache(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public Object getNativeCache() {
            return this;
        }

        @Override
        @Nullable
        public ValueWrapper get(Object key) {
            throw new RuntimeException("Simulated Redis GET failure");
        }

        @Override
        @Nullable
        public <T> T get(Object key, @Nullable Class<T> type) {
            throw new RuntimeException("Simulated Redis GET failure");
        }

        @Override
        @Nullable
        public <T> T get(Object key, Callable<T> valueLoader) {
            throw new RuntimeException("Simulated Redis GET failure");
        }

        @Override
        public void put(Object key, @Nullable Object value) {
            throw new RuntimeException("Simulated Redis PUT failure");
        }

        @Override
        @Nullable
        public ValueWrapper putIfAbsent(Object key, @Nullable Object value) {
            throw new RuntimeException("Simulated Redis PUT failure");
        }

        @Override
        public void evict(Object key) {
            throw new RuntimeException("Simulated Redis EVICT failure");
        }

        @Override
        public boolean evictIfPresent(Object key) {
            throw new RuntimeException("Simulated Redis EVICT failure");
        }

        @Override
        public void clear() {
            throw new RuntimeException("Simulated Redis CLEAR failure");
        }

        @Override
        public boolean invalidate() {
            throw new RuntimeException("Simulated Redis CLEAR failure");
        }
    }
}
