package com.demo.service;
import java.util.List;

/**
 * 商品 RAG 文档准备服务
 *
 * 作用：
 * 1. 根据商品最新数据生成 product_rag_doc
 * 2. 只负责把 MySQL 中的 RAG 元数据准备好
 * 3. 暂时不直接操作 Qdrant，Qdrant 同步放到下一阶段
 */
public interface ProductRagPrepareService {

    /**
     * 为单个商品生成或刷新 RAG 文档元数据
     */
    void prepareProduct(Long productId);

    /**
     * 商品删除后，清理对应的 RAG 文档元数据
     */
    void removeProduct(Long productId);

    /**
     * 分类变更后，刷新该分类下所有商品的 RAG 文档，并返回受影响商品 ID。
     */
    List<Long> prepareProductsByCategory(Long categoryId);
    /**
     * 全量刷新所有商品 RAG 文档
     */
    List<Long> prepareAllProducts();
}