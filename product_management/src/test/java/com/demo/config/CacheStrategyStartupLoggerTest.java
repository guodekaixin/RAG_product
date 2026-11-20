package com.demo.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 缓存策略启动日志测试。
 *
 * 测试目的：
 * 验证启动日志组件可以通过 RedisConnectionFactory 执行 Redis ping，
 * 并且不会依赖 RedisTemplate 泛型 Bean。
 *
 * 为什么这样测：
 * 之前启动失败的根因是 CacheStrategyStartupLogger 强制注入
 * RedisTemplate<String, Object>，但当前项目没有这个精确泛型 Bean。
 * 改成 RedisConnectionFactory 后，启动日志组件只依赖 Redis 自动配置的核心连接工厂。
 */
class CacheStrategyStartupLoggerTest {

    @Test
    void shouldCheckRedisAvailabilityWithConnectionFactory() {
        CacheManager cacheManager = mock(RedisCacheManager.class);
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
        RedisConnection connection = mock(RedisConnection.class);

        when(connectionFactory.getConnection()).thenReturn(connection);
        when(connection.ping()).thenReturn("PONG");
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                () -> Instant.parse("2026-06-03T10:00:00Z")
        );

        CacheStrategyStartupLogger logger =
                new CacheStrategyStartupLogger(cacheManager, connectionFactory, availability);

        assertDoesNotThrow(() -> logger.run());

        verify(connectionFactory).getConnection();
        verify(connection).ping();
        verify(connection).close();
        assertTrue(availability.canUseRedisCache());
    }
}
