package com.demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.stereotype.Component;

/**
 * Redis 缓存降级错误处理器。
 *
 * 作用：
 * 当 Spring Cache 在执行缓存读写、删除、清空操作时发生异常，
 * 这里负责“吞掉缓存异常”，避免异常继续向上抛到 Controller，
 * 从而避免 Redis 不可用时业务接口直接返回 500。
 *
 * 设计原则：
 * 1. Redis 可用时：正常使用 Redis 缓存。
 * 2. Redis 不可用时：缓存操作失败，但业务逻辑继续执行。
 * 3. 降级方式：不切换到内存缓存，而是临时跳过缓存。
 *
 * 为什么不使用内存缓存：
 * 内存缓存虽然看起来能兜底，但会带来容量不可控、TTL 不一致、
 * 多实例数据不一致等问题。你的需求只要求“业务功能不受影响”，
 * 所以跳过缓存是更简单、更稳定的方案。
 */
@Component
public class RedisCacheFallbackErrorHandler implements CacheErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(RedisCacheFallbackErrorHandler.class);

    private final RedisCacheAvailability redisCacheAvailability;

    public RedisCacheFallbackErrorHandler(RedisCacheAvailability redisCacheAvailability) {
        this.redisCacheAvailability = redisCacheAvailability;
    }

    /**
     * 处理缓存读取异常。
     *
     * 触发场景：
     * 方法上有 @Cacheable，Spring 先去 Redis 查询缓存。
     * 如果 Redis 容器未启动、网络断开、连接超时，就会进入这里。
     *
     * 降级效果：
     * 不抛异常，让 Spring 继续执行原始业务方法。
     * 例如继续查 MySQL，然后把查询结果返回给前端。
     */
    @Override
    public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
        redisCacheAvailability.markRedisUnavailable(exception.getMessage());
        log.warn(
                "Redis cache GET failed, fallback to business method. cache={}, key={}, reason={}",
                getCacheName(cache),
                key,
                exception.getMessage()
        );
    }

    /**
     * 处理缓存写入异常。
     *
     * 触发场景：
     * @Cacheable 方法执行完业务查询后，Spring 准备把结果写入 Redis。
     *
     * 降级效果：
     * 写缓存失败不影响接口返回。
     * 本次请求仍然把数据库查询结果返回给前端，只是没有成功写入缓存。
     */
    @Override
    public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
        redisCacheAvailability.markRedisUnavailable(exception.getMessage());
        log.warn(
                "Redis cache PUT failed, response will still be returned. cache={}, key={}, reason={}",
                getCacheName(cache),
                key,
                exception.getMessage()
        );
    }

    /**
     * 处理缓存删除异常。
     *
     * 触发场景：
     * 方法上有 @CacheEvict，例如新增、修改、删除商品后要清理缓存。
     *
     * 降级效果：
     * 删除缓存失败不影响业务写操作本身。
     *
     * 注意：
     * 如果 Redis 当时只是短暂异常，旧缓存可能暂时残留。
     * 但你的 Redis 缓存已经有 TTL，最终会自动过期。
     */
    @Override
    public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
        redisCacheAvailability.markRedisUnavailable(exception.getMessage());
        log.warn(
                "Redis cache EVICT failed, business operation will continue. cache={}, key={}, reason={}",
                getCacheName(cache),
                key,
                exception.getMessage()
        );
    }

    /**
     * 处理缓存清空异常。
     *
     * 触发场景：
     * @CacheEvict(allEntries = true)，例如商品变动后清空分页缓存。
     *
     * 降级效果：
     * 清空缓存失败不影响业务方法返回。
     */
    @Override
    public void handleCacheClearError(RuntimeException exception, Cache cache) {
        redisCacheAvailability.markRedisUnavailable(exception.getMessage());
        log.warn(
                "Redis cache CLEAR failed, business operation will continue. cache={}, reason={}",
                getCacheName(cache),
                exception.getMessage()
        );
    }

    /**
     * 安全获取缓存名称。
     *
     * 为什么单独封装：
     * 日志里需要显示哪个缓存空间出错，例如 productDetail/productPage。
     * 但为了防御极端情况，cache 为 null 时也不能因为日志代码再抛异常。
     */
    private String getCacheName(Cache cache) {
        return cache == null ? "unknown" : cache.getName();
    }
}
