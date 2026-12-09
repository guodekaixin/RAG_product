package com.demo.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RAG 模块配置类
 *
 * 作用：
 * 1. 把 application.yml 中 rag 开头的配置映射到 Java 对象
 * 2. 后面 HTTP 客户端、同步服务都可以直接注入这个配置类
 */
@Data
@Component
@ConfigurationProperties(prefix = "rag")
public class RagProperties {

    /**
     * 是否开启 RAG 功能
     */
    private boolean enabled = true;

    /**
     * 独立 RAG 服务的基础地址
     * 例如：http://localhost:8001
     */
    private String serviceBaseUrl;

    /**
     * 商品同步接口路径
     */
    private String syncProductPath = "/api/rag/sync/product";

    /**
     * 分类同步接口路径
     */
    private String syncCategoryPath = "/api/rag/sync/category";

    /**
     * 语义搜索接口路径。
     */
    private String searchPath = "/api/rag/search";

    /**
     * 商品向量删除接口路径。
     */
    private String deleteProductPath = "/api/rag/delete/product";

    /**
     * 检索增强生成接口路径。
     */
    private String answerPath = "/api/rag/answer";

    /**
     * 流式检索增强生成接口路径。
     */
    private String answerStreamPath = "/api/rag/answer/stream";

    /**
     * 连接超时，单位毫秒
     */
    private int connectTimeoutMs = 3000;

    /**
     * 读取超时，单位毫秒
     */
    private int readTimeoutMs = 10000;
}