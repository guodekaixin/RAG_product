package com.demo.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Redis 缓存可用性门控测试。
 *
 * 这个类只测试一个问题：
 * 当 Redis 第一次失败后，系统能不能在一小段时间内主动跳过 Redis 缓存。
 *
 * 为什么需要这个测试：
 * 1. 之前的 RedisCacheFallbackErrorHandler 只能“吞掉异常”，避免接口 500。
 * 2. 但是它不能阻止下一次请求继续连接 Redis。
 * 3. Redis 没启动时，每次连接都可能等待超时，所以分页查询会变慢。
 * 4. RedisCacheAvailability 的职责就是记录一个冷却时间窗口，在窗口内告诉缓存层“先别碰 Redis”。
 */
class RedisCacheAvailabilityTest {

    @Test
    void shouldAllowRedisBeforeAnyFailure() {
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                Instant::now
        );

        assertTrue(availability.canUseRedisCache());
    }

    @Test
    void shouldSkipRedisDuringCooldownAfterFailure() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-06-03T10:00:00Z"));
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                now::get
        );

        availability.markRedisUnavailable("connect failed");

        assertFalse(availability.canUseRedisCache());
    }

    @Test
    void shouldTryRedisAgainAfterCooldownExpires() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-06-03T10:00:00Z"));
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                now::get
        );

        availability.markRedisUnavailable("connect failed");
        now.set(Instant.parse("2026-06-03T10:00:31Z"));

        assertTrue(availability.canUseRedisCache());
    }

    @Test
    void shouldAllowRedisImmediatelyAfterSuccess() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-06-03T10:00:00Z"));
        RedisCacheAvailability availability = new RedisCacheAvailability(
                Duration.ofSeconds(30),
                now::get
        );

        availability.markRedisUnavailable("connect failed");
        availability.markRedisAvailable();

        assertTrue(availability.canUseRedisCache());
    }
}
