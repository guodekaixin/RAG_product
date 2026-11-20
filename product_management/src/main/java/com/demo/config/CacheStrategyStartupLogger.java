package com.demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Component;

/**
 * 缓存策略启动日志组件。
 *
 * 作用：
 * 在 Spring Boot 启动完成后，主动检查 Redis 当前是否可连接，
 * 并把当前缓存策略输出到终端，方便开发者判断项目当前状态。
 *
 * 当前策略：
 * 1. Redis 可用：正常使用 RedisCacheManager 进行缓存读写。
 * 2. Redis 不可用：项目仍然启动；后续缓存操作失败时，
 *    由 RedisCacheFallbackErrorHandler 记录 WARN 日志并放行业务方法。
 *
 * 为什么这里注入 RedisConnectionFactory，而不是 RedisTemplate：
 * 1. 这个类只需要执行 ping，不需要读写具体 Redis 数据。
 * 2. RedisConnectionFactory 是 Spring Boot Redis 自动配置一定会提供的核心连接组件。
 * 3. 直接依赖连接工厂可以避免 RedisTemplate 泛型 Bean 匹配失败导致项目无法启动。
 */
@Component
public class CacheStrategyStartupLogger implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CacheStrategyStartupLogger.class);

    private final CacheManager cacheManager;
    private final RedisConnectionFactory redisConnectionFactory;
    private final RedisCacheAvailability redisCacheAvailability;

    /**
     * 构造方法。
     *
     * @param cacheManager 当前 Spring Cache 实际使用的缓存管理器
     * @param redisConnectionFactory Redis 连接工厂，用于 ping Redis 服务
     */
    public CacheStrategyStartupLogger(CacheManager cacheManager,
                                      RedisConnectionFactory redisConnectionFactory,
                                      RedisCacheAvailability redisCacheAvailability) {
        this.cacheManager = cacheManager;
        this.redisConnectionFactory = redisConnectionFactory;
        this.redisCacheAvailability = redisCacheAvailability;
    }

    /**
     * Spring Boot 启动完成后执行。
     *
     * 输出内容：
     * 1. 当前 CacheManager 类型。
     * 2. Redis 当前是否可用。
     *
     * 这个方法只做状态提示，不决定业务是否继续。
     * 真正保证“Redis 异常时业务继续”的是 RedisCacheFallbackErrorHandler。
     */
    @Override
    public void run(String... args) {
        log.info("Cache manager type: {}", cacheManager.getClass().getSimpleName());

        if (isRedisAvailable()) {
            redisCacheAvailability.markRedisAvailable();
            log.info("Cache strategy: Redis enabled. Cache operations use Redis.");
        } else {
            redisCacheAvailability.markRedisUnavailable("startup ping failed");
            log.warn("Cache strategy: Redis unavailable. Redis cache will be skipped temporarily and business methods continue without cache.");
        }
    }

    /**
     * 检查 Redis 是否可用。
     *
     * 实现细节：
     * 1. 从 RedisConnectionFactory 获取连接。
     * 2. 执行 Redis PING 命令。
     * 3. 返回 PONG 时认为 Redis 当前可用。
     *
     * 异常处理：
     * Redis 未启动、端口不通、认证失败、网络超时等异常都会被捕获。
     * 捕获后返回 false，避免启动日志检查本身影响应用启动。
     */
    private boolean isRedisAvailable() {
        try (RedisConnection connection = redisConnectionFactory.getConnection()) {
            String pong = connection.ping();
            return "PONG".equalsIgnoreCase(pong);
        } catch (RuntimeException exception) {
            log.warn("Redis ping failed during startup. reason={}", exception.getMessage());
            return false;
        }
    }
}
