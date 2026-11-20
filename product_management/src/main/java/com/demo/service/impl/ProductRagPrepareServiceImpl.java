package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.entity.Category;
import com.demo.entity.Product;
import com.demo.entity.ProductRagDoc;
import com.demo.mapper.CategoryMapper;
import com.demo.mapper.ProductMapper;
import com.demo.rag.ProductRagDocumentBuilder;
import com.demo.rag.RagSyncStatus;
import com.demo.rag.RagVisibilityScope;
import com.demo.service.ProductRagDocService;
import com.demo.service.ProductRagPrepareService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品 RAG 文档准备服务实现
 *
 * 作用：
 * 1. 从 product/category 读取最新业务数据
 * 2. 生成标准商品文档 source_text
 * 3. 计算 source_hash
 * 4. 写入 product_rag_doc，并标记为 PENDING
 */
@Service
public class ProductRagPrepareServiceImpl implements ProductRagPrepareService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final ProductRagDocService productRagDocService;
    private final ProductRagDocumentBuilder productRagDocumentBuilder;

    public ProductRagPrepareServiceImpl(ProductMapper productMapper,
                                        CategoryMapper categoryMapper,
                                        ProductRagDocService productRagDocService,
                                        ProductRagDocumentBuilder productRagDocumentBuilder) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.productRagDocService = productRagDocService;
        this.productRagDocumentBuilder = productRagDocumentBuilder;
    }

    /**
     * 为单个商品准备 RAG 文档元数据
     *
     * 调用路径：
     * - 上游：ProductService.create/update/delete() → ProductRagPrepareService.prepareProduct()
     * - 下游：→ ProductMapper.selectById() [查询商品]
     *        → CategoryMapper.selectById() [查询分类]
     *        → ProductRagDocumentBuilder.build() [生成标准文本]
     *        → ProductRagDocumentBuilder.sha256() [计算哈希]
     *        → ProductRagDocService.saveOrUpdateDoc() [保存到 MySQL]
     *
     * @param productId 商品 ID
     */
    @Override
    public void prepareProduct(Long productId) {
        // ↓ 步骤1：查询商品信息
        Product product = productMapper.selectById(productId);

        // 商品不存在时，清理 RAG 元数据，避免留下孤立记录。
        if (product == null) {
            // ↓ 直接删除 RAG 元数据记录
            productRagDocService.removeByProductId(productId);
            return;
        }

        // ↓ 步骤2：查询分类信息（用于构建完整的商品文档）
        Category category = categoryMapper.selectById(product.getCategoryId());
        String categoryName = category == null ? null : category.getName();

        // ↓ 步骤3：使用 DocumentBuilder 生成标准文本和哈希值
        //    例如："商品ID：1001\n商品名称：iPhone 15 Pro\n..."
        String sourceText = productRagDocumentBuilder.build(product, categoryName);
        //    例如："a3f5b8c2d1e4f6g7h8i9j0k1l2m3n4o5p6q7r8s9t0u1v2w3x4y5z6"
        String sourceHash = productRagDocumentBuilder.sha256(sourceText);

        // ↓ 步骤4：查询现有的 RAG 文档记录（如果存在）
        ProductRagDoc existing = productRagDocService.getByProductId(productId);

        // ↓ 步骤5：增量更新判断 - 如果文本未变化，跳过同步
        //    对比新计算的 hash 与数据库中已保存的 hash
        if (existing != null && sourceHash.equals(existing.getSourceHash())) {
            // 文本没有变化，无需重新同步到向量库，直接返回
            return;
        }

        // ↓ 步骤6：构建新的 RAG 文档元数据对象
        ProductRagDoc doc = new ProductRagDoc();
        doc.setProductId(productId);              // 主键：商品 ID
        doc.setSourceText(sourceText);            // 核心字段：标准化后的商品文本
        doc.setSourceHash(sourceHash);            // 核心字段：文本的 SHA-256 哈希
        doc.setVisibilityScope(resolveVisibilityScope(product, category));  // 可见范围：PUBLIC 或 ADMIN_ONLY
        doc.setSyncStatus(RagSyncStatus.PENDING); // 状态：标记为"待同步"，等待异步同步服务处理
        doc.setLastError(null);                   // 清空之前的错误信息

        // ↓ 步骤7：保留旧的 Qdrant 向量信息（平滑过渡策略）
        //    原因：在新向量同步成功之前，旧向量仍然可用，避免数据断层
        if (existing != null) {
            doc.setEmbeddingModel(existing.getEmbeddingModel());   // 保留：使用的嵌入模型名称
            doc.setQdrantPointId(existing.getQdrantPointId());     // 保留：Qdrant 中的向量 ID
            doc.setLastSyncedAt(existing.getLastSyncedAt());       // 保留：上次成功同步的时间
        }

        // ↓ 步骤8：保存或更新到 MySQL 的 product_rag_doc 表
        //    - 如果记录不存在 → INSERT
        //    - 如果记录已存在 → UPDATE
        //    后续：异步同步服务会检测到 PENDING 状态，调用外部 RAG 服务生成向量
        productRagDocService.saveOrUpdateDoc(doc);
    }

    /**
     * 删除商品的 RAG 文档元数据
     *
     * 调用路径：
     * - 上游：ProductService.delete() → ProductRagPrepareService.removeProduct()
     * - 下游：→ ProductRagDocService.removeByProductId() [DELETE FROM product_rag_doc]
     *
     * @param productId 商品 ID
     */
    @Override
    public void removeProduct(Long productId) {
        // ↓ 直接从 MySQL 中删除该商品的 RAG 元数据记录
        productRagDocService.removeByProductId(productId);
    }

    /**
     * 批量刷新某个分类下所有商品的 RAG 文档元数据
     *
     * 调用路径：
     * - 上游：CategoryService.update() → ProductRagPrepareService.prepareProductsByCategory()
     *          （当分类名称或状态变化时触发）
     * - 下游：→ ProductMapper.selectList() [查询该分类下的所有商品]
     *        → 循环调用 prepareProduct() [为每个商品重新生成 RAG 文档]
     *
     * 使用场景：
     * - 分类名称修改：需要重新生成该分类下所有商品的 RAG 文档（因为文档中包含分类名称）
     * - 分类状态变更：启用/禁用分类时，需要更新该分类下所有商品的可见性范围
     *
     * @param categoryId 分类 ID
     * @return 已处理的商品 ID 列表，用于后续同步到向量数据库
     */
    @Override
    public List<Long> prepareProductsByCategory(Long categoryId) {
        // 步骤1：构建查询条件，筛选指定分类下的所有商品
        LambdaQueryWrapper<Product> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Product::getCategoryId, categoryId);  // WHERE category_id = ?

        // 步骤2：从 MySQL 查询该分类下的所有商品记录
        List<Product> products = productMapper.selectList(queryWrapper);

        // 步骤3：初始化结果列表，用于记录已处理的商品 ID
        List<Long> productIds = new java.util.ArrayList<>();

        // 步骤4：遍历每个商品，为其准备 RAG 文档元数据
        for (Product product : products) {
            // 调用单个商品处理方法，内部会：
            // 1. 生成标准化的商品文本（包含分类名称）
            // 2. 计算文本哈希值
            // 3. 判断是否需要更新（对比哈希值）
            // 4. 保存到 product_rag_doc 表，标记为 PENDING 状态
            prepareProduct(product.getId());
            
            // 将已处理的商品 ID 添加到结果列表
            productIds.add(product.getId());
        }

        // 步骤5：返回所有已处理的商品 ID 列表
        // 返回值可用于：
        // - 统计本次操作影响了多少个商品
        // - 后续触发批量同步到 Qdrant 向量数据库
        return productIds;
    }

    /**
     * 根据商品和分类状态决定文档可见范围
     *
     * 调用路径：
     * - 上游：prepareProduct() → resolveVisibilityScope()
     * - 下游：→ 返回 RagVisibilityScope.PUBLIC 或 ADMIN_ONLY
     *
     * 规则：
     * 1. 商品上架(status=1) 且 分类启用(status=1) → PUBLIC（普通用户可搜索）
     * 2. 商品下架 或 分类禁用 → ADMIN_ONLY（仅管理员可见）
     *
     * @param product  商品实体
     * @param category 分类实体（可能为 null）
     * @return 可见范围常量：PUBLIC 或 ADMIN_ONLY
     */
    private String resolveVisibilityScope(Product product, Category category) {
        // ↓ 判断商品是否上架：status == 1 表示已上架
        boolean productVisible = product.getStatus() != null && product.getStatus() == 1;
        
        // ↓ 判断分类是否启用：category 存在且 status == 1 表示已启用
        boolean categoryVisible = category != null
                && category.getStatus() != null
                && category.getStatus() == 1;

        // ↓ 决策：只有商品和分类都可见时，才对普通用户开放
        if (productVisible && categoryVisible) {
            return RagVisibilityScope.PUBLIC;      // ← 普通用户可搜索
        }

        return RagVisibilityScope.ADMIN_ONLY;      // ← 仅管理员可见
    }
    /**
     * 准备所有产品的 RAG 文档数据
     * <p>
     * 遍历数据库中所有产品，为每个产品调用 prepareProduct 方法生成或更新
     * ProductRagDoc 记录，用于后续同步到 RAG 搜索引擎。
     *
     * @return 已处理的产品 ID 列表
     */
    @Override
    public List<Long> prepareAllProducts() {
        List<Product> products = productMapper.selectList(null);

        List<Long> productIds = new java.util.ArrayList<>();

        for (Product product : products) {
            prepareProduct(product.getId());
            productIds.add(product.getId());
        }

        return productIds;
    }
}