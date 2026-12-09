package com.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 异步与调度配置。
 *
 * 作用：
 * 1. 开启 @Async，让 RAG 同步不阻塞商品主流程
 * 2. 开启 @Scheduled，用于定时补偿 PENDING/FAILED 的 RAG 文档
 * 3. 提供一个专用线程池 ragSyncExecutor，避免占用 Web 请求线程
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {

    @Bean(name = "ragSyncExecutor")
    public Executor ragSyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("rag-sync-");
        // 把调用线程的 MDC（含 traceId）带到异步线程，保证异步日志可追踪
        executor.setTaskDecorator(runnable -> {
            java.util.Map<String, String> context = org.slf4j.MDC.getCopyOfContextMap();
            return () -> {
                if (context != null) {
                    org.slf4j.MDC.setContextMap(context);
                }
                try {
                    runnable.run();
                } finally {
                    org.slf4j.MDC.clear();
                }
            };
        });
        executor.initialize();
        return executor;
    }
}
