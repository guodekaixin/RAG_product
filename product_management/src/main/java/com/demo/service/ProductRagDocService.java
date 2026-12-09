package com.demo.service;

import com.demo.entity.ProductRagDoc;
import java.util.List;

/**
 * 商品 RAG 文档元数据服务接口
 *
 * 作用：
 * 1. 对 product_rag_doc 表做统一业务封装
 * 2. 后续商品和分类变更时，都通过这个服务维护同步状态
 */
public interface ProductRagDocService {

    ProductRagDoc getByProductId(Long productId);
    List<ProductRagDoc> listRetryableDocs();

    void saveOrUpdateDoc(ProductRagDoc doc);

    void removeByProductId(Long productId);

    void markSyncSuccess(Long productId, String embeddingModel, String qdrantPointId);

    void markSyncFailed(Long productId, String errorMessage);

    /**
     * 查询全部商品 RAG 文档状态（后台 RAG 运维用）。
     */
    List<ProductRagDoc> listAll();

}