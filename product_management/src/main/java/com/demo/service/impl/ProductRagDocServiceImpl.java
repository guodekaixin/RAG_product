package com.demo.service.impl;

import com.demo.entity.ProductRagDoc;
import com.demo.mapper.ProductRagDocMapper;
import com.demo.rag.RagSyncStatus;
import com.demo.service.ProductRagDocService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.util.List;


/**
 * 商品 RAG 文档元数据服务实现
 *
 * 作用：
 * 1. 统一维护 product_rag_doc 表的数据
 * 2. 后面商品/分类修改时，会先更新这里，再调用外部 RAG 服务
 */
@Service
public class ProductRagDocServiceImpl implements ProductRagDocService {

    private final ProductRagDocMapper productRagDocMapper;

    public ProductRagDocServiceImpl(ProductRagDocMapper productRagDocMapper) {
        this.productRagDocMapper = productRagDocMapper;
    }

    @Override
    public List<ProductRagDoc> listAll() {
        return productRagDocMapper.selectList(
                new LambdaQueryWrapper<ProductRagDoc>().orderByAsc(ProductRagDoc::getProductId)
        );
    }

    /**
     * 根据商品 ID 查询 RAG 文档元数据
     *
     * @param productId 商品 ID（同时也是主键）
     * @return RAG 文档元数据对象，如果不存在则返回 null
     */
    @Override
    public ProductRagDoc getByProductId(Long productId) {
        // 直接通过主键查询，MyBatis-Plus 自动生成 SELECT 语句
        return productRagDocMapper.selectById(productId);
    }

    /**
     * 保存或更新 RAG 文档元数据
     *
     * 策略：
     * 1. 先根据 productId 查询是否已存在记录
     * 2. 如果不存在，执行 INSERT 操作
     * 3. 如果已存在，执行 UPDATE 操作
     *
     * 使用场景：
     * - 商品新增时，首次创建 RAG 文档记录
     * - 商品修改时，更新已有的 RAG 文档记录
     *
     * @param doc RAG 文档元数据对象，必须包含 productId
     */
    @Override
    public void saveOrUpdateDoc(ProductRagDoc doc) {
        // 检查该商品是否已有 RAG 文档记录
        ProductRagDoc existing = productRagDocMapper.selectById(doc.getProductId());

        // 不存在就插入，存在就更新
        if (existing == null) {
            // 首次创建：INSERT INTO product_rag_doc ...
            productRagDocMapper.insert(doc);
        } else {
            // 更新已有记录：UPDATE product_rag_doc SET ... WHERE id = ?
            productRagDocMapper.updateById(doc);
        }
    }

    /**
     * 根据商品 ID 删除 RAG 文档元数据
     *
     * 使用场景：
     * - 商品被删除时，同步清理对应的 RAG 文档记录
     * - 保证数据一致性，避免产生孤立记录
     *
     * @param productId 商品 ID（主键）
     */
    @Override
    public void removeByProductId(Long productId) {
        // 执行 DELETE FROM product_rag_doc WHERE id = ?
        productRagDocMapper.deleteById(productId);
    }

    /**
     * 标记同步成功
     *
     * 当外部 RAG 服务成功处理商品文档后，调用此方法更新状态。
     *
     * 更新内容：
     * 1. sync_status → SUCCESS（同步成功）
     * 2. embedding_model → 记录使用的嵌入模型名称
     * 3. qdrant_point_id → 记录在向量数据库中的文档 ID
     * 4. last_synced_at → 记录最后同步时间
     * 5. last_error → 清空之前的错误信息
     *
     * @param productId 商品 ID
     * @param embeddingModel 使用的嵌入模型（如 "text-embedding-ada-002"）
     * @param qdrantPointId 在 Qdrant 向量数据库中的文档点 ID
     */
    @Override
    public void markSyncSuccess(Long productId, String embeddingModel, String qdrantPointId) {
        // 查询当前的 RAG 文档记录
        ProductRagDoc doc = productRagDocMapper.selectById(productId);
        if (doc == null) {
            // 如果记录不存在，直接返回，不做任何操作
            return;
        }

        // 更新同步状态为成功
        doc.setSyncStatus(RagSyncStatus.SUCCESS);
        // 记录使用的嵌入模型
        doc.setEmbeddingModel(embeddingModel);
        // 记录向量数据库中的文档 ID
        doc.setQdrantPointId(qdrantPointId);
        // 记录同步时间
        doc.setLastSyncedAt(LocalDateTime.now());
        // 清空之前的错误信息（因为这次成功了）
        doc.setLastError(null);

        // 执行更新操作
        productRagDocMapper.updateById(doc);

        // 显式清空 last_error：MyBatis-Plus 默认忽略 null 字段，需用 UpdateWrapper 才能置空
        productRagDocMapper.update(null,
                new LambdaUpdateWrapper<ProductRagDoc>()
                        .eq(ProductRagDoc::getProductId, productId)
                        .set(ProductRagDoc::getLastError, null));
    }

    /**
     * 标记同步失败
     *
     * 当外部 RAG 服务处理失败时，调用此方法记录错误信息。
     *
     * 更新内容：
     * 1. sync_status → FAILED（同步失败）
     * 2. last_error → 记录错误信息（最多 500 字符）
     *
     * 注意：
     * - 不更新 last_synced_at，因为同步并未成功完成
     * - 错误信息会被截断，防止过长导致数据库字段溢出
     *
     * @param productId 商品 ID
     * @param errorMessage 错误信息描述
     */
    @Override
    public void markSyncFailed(Long productId, String errorMessage) {
        // 查询当前的 RAG 文档记录
        ProductRagDoc doc = productRagDocMapper.selectById(productId);
        if (doc == null) {
            // 如果记录不存在，直接返回，不做任何操作
            return;
        }

        // 更新同步状态为失败
        doc.setSyncStatus(RagSyncStatus.FAILED);

        // 错误信息过长时截断，避免撑爆字段长度
        if (StringUtils.hasText(errorMessage) && errorMessage.length() > 500) {
            // 截取前 500 个字符，防止数据库 VARCHAR 字段溢出
            errorMessage = errorMessage.substring(0, 500);
        }

        // 记录错误信息
        doc.setLastError(errorMessage);
        // 执行更新操作
        productRagDocMapper.updateById(doc);
    }
    /**
     * 查询需要重试同步的文档列表
     * <p>
     * 返回所有同步状态为 PENDING（待处理）或 FAILED（失败）的 RAG 文档，
     * 用于定时任务或手动触发重试机制。
     *
     * @return 需要同步的 ProductRagDoc 列表
     */
    @Override
    public List<ProductRagDoc> listRetryableDocs() {
        LambdaQueryWrapper<ProductRagDoc> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(
                ProductRagDoc::getSyncStatus,
                RagSyncStatus.PENDING,
                RagSyncStatus.FAILED
        );

        return productRagDocMapper.selectList(queryWrapper);
    }
}