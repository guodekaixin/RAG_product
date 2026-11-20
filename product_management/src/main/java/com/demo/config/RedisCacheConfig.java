package com.demo.config;

import com.demo.common.CacheNames;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.Duration;
import java.util.Map;

/**
 * Redis 缓存配置类
 * 用于配置 Spring Cache 使用 Redis 作为缓存实现
 */
@Configuration
public class RedisCacheConfig {

    /**
     * 配置缓存管理器
     * 将 Spring Cache 抽象与 Redis 具体实现进行绑定
     *
     * @param redisConnectionFactory Redis 连接工厂，由 Spring Boot 自动配置提供
     * @return CacheManager 缓存管理器实例
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory redisConnectionFactory,
                                     RedisCacheAvailability redisCacheAvailability) {
        // 1. 创建并配置专用的 ObjectMapper
        // 作用：解决 Java 8 日期时间序列化问题和反序列化类型丢失问题
        ObjectMapper objectMapper = new ObjectMapper();
        
        // 注册 Java 8 日期时间模块，支持 LocalDateTime 等类型的序列化
        objectMapper.registerModule(new JavaTimeModule());
        
        // 禁用将日期序列化为时间戳，保持可读的 ISO-8601 格式（如 "2026-05-22T16:12:20"）
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
        // 【关键修复】启用默认类型信息，解决反序列化时变成 LinkedHashMap 的问题
        // 原理：Jackson 会在 JSON 中存储类的全名（如 "@class": "com.demo.vo.ProductVO"）
        // 这样从 Redis 读取数据时，就能准确还原成原始的 Java 对象类型
        objectMapper.activateDefaultTyping(
                objectMapper.getPolymorphicTypeValidator(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );

        // 2. 定义基础缓存配置（所有缓存的默认配置）
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                // 设置缓存条目的默认过期时间为 30 分钟
                .entryTtl(Duration.ofMinutes(30))
                // 禁止缓存 null 值，避免缓存穿透（即查询不存在的数据也存入缓存）
                .disableCachingNullValues()
                // 配置 Key 的序列化方式：使用 String 序列化，保证 Key 的可读性
                .serializeKeysWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer())
                )
                // 配置 Value 的序列化方式：使用自定义的 ObjectMapper 进行 JSON 序列化
                // 这样可以正确处理 Java 8 日期时间和保留类型信息
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(
                                new GenericJackson2JsonRedisSerializer(objectMapper)
                        )
                );
        // 3. 为不同缓存空间设置差异化的 TTL 配置
        // 目的：根据数据变化频率设置不同的过期时间，优化缓存命中率
        Map<String, RedisCacheConfiguration> cacheConfigurations = Map.of(
                // 分类列表：变化较少，缓存 30 分钟
                CacheNames.CATEGORY_LIST, defaultConfig.entryTtl(Duration.ofMinutes(30)),
                // 商品详情：包含关联数据，可能变化较频繁，缓存 1 小时
                CacheNames.PRODUCT_DETAIL, defaultConfig.entryTtl(Duration.ofHours(1)),
                // 商品分页列表：条件多、变动比详情更频繁，先缓存 15 分钟
                CacheNames.PRODUCT_PAGE, defaultConfig.entryTtl(Duration.ofMinutes(15))
        );

        // 4. 构建并返回 Redis 缓存管理器
        RedisCacheManager redisCacheManager = RedisCacheManager.builder(redisConnectionFactory)
                // 设置默认缓存配置（未在上面 Map 中指定的缓存将使用此配置）
                .cacheDefaults(defaultConfig)
                // 应用差异化缓存配置（为特定缓存空间指定不同的 TTL）
                .withInitialCacheConfigurations(cacheConfigurations)
                // 开启事务感知：确保缓存操作与数据库事务保持一致
                // 如果事务回滚，缓存的更新/删除也会随之回滚
                .transactionAware()
                .build();

        // Redis 可用时：继续使用真实 Redis 缓存。
        // Redis 不可用冷却期内：返回 NoOpCache，避免每次请求都等待 Redis 连接超时。
        return new RedisCacheCircuitBreakerCacheManager(redisCacheManager, redisCacheAvailability);
    }
}
