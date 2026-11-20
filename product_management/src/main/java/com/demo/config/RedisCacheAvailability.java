package com.demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Redis 缓存可用性门控。
 *
 * 这个类不负责真正读写 Redis，只负责回答一个问题：
 * “当前这次请求还要不要尝试访问 Redis 缓存？”
 *
 * 为什么需要它：
 * 1. RedisCacheFallbackErrorHandler 可以避免 Redis 异常导致接口 500。
 * 2. 但是如果每次请求都继续尝试连接 Redis，Redis 未启动时仍然会反复等待连接超时。
 * 3. 这里用一个短暂冷却期记录 Redis 不可用状态。
 * 4. 冷却期内直接跳过缓存，让查询分页这类接口直接走数据库，避免每次都卡 Redis 超时。
 */
@Component
public class RedisCacheAvailability {

    private static final Logger log = LoggerFactory.getLogger(RedisCacheAvailability.class);

    /**
     * Redis 失败后的默认冷却时间。
     *
     * 设为 30 秒的原因：
     * 1. 足够避免开发环境里每个请求都等待 Redis 超时。
     * 2. 又不会太长，Redis 容器重新启动后最多等待几十秒就会再次尝试使用 Redis。
     */
    private static final Duration DEFAULT_COOLDOWN = Duration.ofSeconds(30);

    private final Duration cooldown;
    private final Supplier<Instant> clock;

    /**
     * volatile 保证多线程请求能看到最新状态。
     *
     * Spring Boot Web 应用中，不同 HTTP 请求可能由不同线程处理。
     * 一个线程发现 Redis 不可用后，其他线程也应该尽快跳过 Redis。
     */
    private volatile Instant skipRedisUntil;

    public RedisCacheAvailability() {
        this(DEFAULT_COOLDOWN, Instant::now);
    }

    RedisCacheAvailability(Duration cooldown, Supplier<Instant> clock) {
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /**
     * 判断当前是否允许访问 Redis 缓存。
     *
     * 返回 true：
     * Redis 没有失败记录，或者冷却期已经结束，可以重新尝试 Redis。
     *
     * 返回 false：
     * Redis 最近失败过，并且还在冷却期内，本次请求应该直接跳过缓存。
     */
    public boolean canUseRedisCache() {
        Instant currentSkipUntil = skipRedisUntil;
        return currentSkipUntil == null || !clock.get().isBefore(currentSkipUntil);
    }

    /**
     * 标记 Redis 当前不可用。
     *
     * 由 RedisCacheFallbackErrorHandler 在捕获 Redis 异常时调用。
     * 调用后的一段冷却期内，RedisCacheCircuitBreakerCacheManager 会返回 NoOpCache，
     * 从源头避免继续连接 Redis。
     */
    public void markRedisUnavailable(String reason) {
        Instant currentTime = clock.get();
        Instant nextSkipUntil = currentTime.plus(cooldown);
        skipRedisUntil = nextSkipUntil;

        log.warn(
                "Redis unavailable, skip Redis cache until {}. reason={}",
                nextSkipUntil,
                reason
        );
    }

    /**
     * 标记 Redis 当前可用。
     *
     * 由启动检查或后续成功检查调用。
     * Redis 可用后清除冷却状态，后续缓存操作恢复正常 Redis 读写。
     */
    public void markRedisAvailable() {
        skipRedisUntil = null;
    }
}
