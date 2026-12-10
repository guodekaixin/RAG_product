package com.demo.service.impl;
import com.demo.service.ProductService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.ResultCode;
import com.demo.entity.Product;
import com.demo.exception.BusinessException;
import com.demo.mapper.ProductMapper;
import com.demo.vo.ProductVO;
import com.demo.utils.PermissionUtils;
import com.demo.utils.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import static com.demo.common.CacheNames.PRODUCT_PAGE;
import static com.demo.common.CacheNames.PRODUCT_DETAIL;
import com.demo.service.ProductRagPrepareService;
import com.demo.rag.RagSyncAsyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.demo.rag.client.RagSyncClient;
import com.demo.rag.dto.RagSyncResponse;


/**
 * 商品业务逻辑服务
 *
 * 说明：
 * 1. 负责商品的分页查询、详情查询
 * 2. 负责商品新增、删除、修改
 * 3. 负责商品模块中的业务异常抛出
 */
@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final ProductMapper productMapper;
    private final ProductRagPrepareService productRagPrepareService;
    private final RagSyncAsyncService ragSyncAsyncService;
    private final RagSyncClient ragSyncClient;

    public ProductServiceImpl(ProductMapper productMapper,
                              ProductRagPrepareService productRagPrepareService,
                              RagSyncAsyncService ragSyncAsyncService,
                              RagSyncClient ragSyncClient) {
        this.productMapper = productMapper;
        this.productRagPrepareService = productRagPrepareService;
        this.ragSyncAsyncService = ragSyncAsyncService;
        this.ragSyncClient = ragSyncClient;
    }
    /**
     * 分页查询商品列表
     *
     * 支持条件：
     * 1. 商品名称模糊搜索
     * 2. 商品状态筛选
     * 3. 商品分类筛选
     * 说明：
     * 1. 把页码、页大小、名称、状态、分类 id 一起放进 key
     * 2. 这样不同分页条件就不会共用同一个缓存
     * 3. 第一版先直接缓存整个 Page<ProductVO>，方便验证效果
     */
    /**
     * 分页查询商品列表
     *
     * 说明：
     * 1. 使用统一的 key 生成方法，避免把复杂的拼接逻辑直接写在注解里
     * 2. 这样后续如果要调整分页缓存 key 规则，只改一处即可
     */
    @Cacheable(cacheNames = PRODUCT_PAGE, key = "T(String).valueOf(#root.target.buildProductPageCacheKey(#pageNum, #pageSize, #name, #status, #categoryId))")
    public Page<ProductVO> list(long pageNum, long pageSize, String name, Integer status, Long categoryId) {
        // 创建 MyBatis-Plus 分页对象，用于承接分页查询结果
        Page<ProductVO> page = new Page<>(pageNum, pageSize);
        // 按条件查询商品分页数据，并返回给前端
        return productMapper.selectProductPage(page, name, status, categoryId, null);
    }

    @Override
    public Page<ProductVO> listMine(long pageNum, long pageSize, String name, Integer status, Long ownerUserId) {
        Page<ProductVO> page = new Page<>(pageNum, pageSize);
        return productMapper.selectProductPage(page, name, status, null, ownerUserId);
    }

    /**
     * 生成商品分页缓存 key
     *
     * 说明：
     * 1. 把分页参数和筛选条件统一编码成字符串
     * 2. null 显式写成字符串，保证 key 规则稳定
     * 3. 这个方法只负责 key 生成，不参与数据库查询
     */
    public String buildProductPageCacheKey(long pageNum, long pageSize, String name, Integer status, Long categoryId) {
        // 把 name 为空的情况统一转换成字符串 null，保证 key 可预测
        String namePart = name == null ? "null" : name;
        // 把 status 为空的情况统一转换成字符串 null，保证 key 可预测
        String statusPart = status == null ? "null" : String.valueOf(status);
        // 把 categoryId 为空的情况统一转换成字符串 null，保证 key 可预测
        String categoryPart = categoryId == null ? "null" : String.valueOf(categoryId);

        // 按固定格式拼接商品分页缓存 key，避免不同查询条件串缓存
        return "page:" + pageNum
                + ":size:" + pageSize
                + ":name:" + namePart
                + ":status:" + statusPart
                + ":category:" + categoryPart;
    }

    /**
     * 查询商品详情（返回实体）
     *
     * 这个方法主要给：
     * 1. 修改前校验商品是否存在
     * 2. 删除前校验商品是否存在
     *
     * 如果商品不存在，抛出 404 业务异常
     */
    public Product getById(long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        return product;
    }

    /**
     * 查询商品详情（返回前端展示对象）
     *
     * 这个方法给详情接口使用，
     * 返回的数据里会带上 categoryName。
     */
    @Cacheable(cacheNames = PRODUCT_DETAIL , key = "#id")
    public ProductVO getDetailById(long id) {
        ProductVO productVO = productMapper.selectProductDetailById(id);
        if (productVO == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        return productVO;
    }
    /**
     * 新增商品
     *
     * 说明：
     * 1. 新商品会影响商品分页列表结果
     * 2. 所以新增成功后，要清空商品分页缓存
     * 3. 新增前通常不存在商品详情缓存，因此这里不用清 productDetail
     */
    @CacheEvict(cacheNames = PRODUCT_PAGE, allEntries = true)
    public void save(Product product) {
        Long uid = UserContext.getUserId();
        if (uid == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        if (product.getOwnerUserId() == null) {
            product.setOwnerUserId(uid);
        }
        if (product.getStatus() == null) {
            product.setStatus(1);
        }

        // 执行商品新增
        int rows = productMapper.insert(product);
        if (rows <= 0) {
            // 新增失败时抛出业务异常
            throw new BusinessException(ResultCode.ERROR, "新增商品失败");
        }
        // 商品新增成功后，生成 RAG 文档元数据，等待后续同步到 Qdrant。
        productRagPrepareService.prepareProduct(product.getId());
        // 新增商品后立即同步到 Qdrant。
        // 当前是 MVP 同步调用方案，后续可以升级为异步任务。
        syncProductToRagQuietly(product.getId());
    }

    /**
     * 删除商品
     *
     * 说明：
     * 1. 删除后，当前商品详情缓存必须清掉
     * 2. 删除后，商品分页列表总数和内容也会变化，所以要清空商品分页缓存
     */
    @Caching(evict = {
            // 清掉当前商品详情缓存
            @CacheEvict(cacheNames = PRODUCT_DETAIL, key = "#id"),
            // 清空所有商品分页缓存
            @CacheEvict(cacheNames = PRODUCT_PAGE, allEntries = true)
    })
    public void removeById(long id) {
        requireOwnerOrAdmin(getById(id));

        // 删除主库商品前，先尝试删除 Qdrant point，避免留下孤立向量。
        deleteProductFromRagQuietly(id);
        // 执行删除
        int rows = productMapper.deleteById(id);
        if (rows <= 0) {
            // 删除失败时抛出业务异常
            throw new BusinessException(ResultCode.ERROR, "删除商品失败");
        }
        // 商品删除成功后，清理 MySQL 中的 RAG 文档元数据。
        // 下一阶段接入 Qdrant 后，还需要同步删除 Qdrant point。
        productRagPrepareService.removeProduct(id);

    }
    /**
     * 修改商品
     *
     * 说明：
     * 1. 修改后，当前商品详情缓存会过期
     * 2. 修改后，商品分页列表中的数据也可能变化，所以要一起清理
     */
    @Caching(evict = {
            // 清掉当前商品详情缓存
            @CacheEvict(cacheNames = PRODUCT_DETAIL, key = "#product.id"),
            // 清空所有商品分页缓存
            @CacheEvict(cacheNames = PRODUCT_PAGE, allEntries = true)
    })
    public void updateById(Product product) {
        requireOwnerOrAdmin(getById(product.getId()));

        // 执行修改
        int rows = productMapper.updateById(product);
        if (rows <= 0) {
            // 修改失败时抛出业务异常
            throw new BusinessException(ResultCode.ERROR, "修改商品失败");
        }
        // 商品修改成功后，重新生成 RAG 文档元数据。
        productRagPrepareService.prepareProduct(product.getId());

        // 修改商品后重新同步到 Qdrant，保证搜索索引跟 MySQL 尽量一致。
        syncProductToRagQuietly(product.getId());
    }

    @Override
    public void setStatus(long id, Integer status) {
        Product existing = getById(id);
        requireOwnerOrAdmin(existing);
        Product tmp = new Product();
        tmp.setId(id);
        tmp.setStatus(status);
        updateById(tmp);
    }

    @Override
    public java.util.List<ProductVO> listHot(int limit) {
        return productMapper.selectHotProducts(limit);
    }

    private void requireOwnerOrAdmin(Product product) {
        Long uid = UserContext.getUserId();
        if (uid == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        boolean admin = "ADMIN".equalsIgnoreCase(UserContext.getRoleCode());
        if (!admin && !uid.equals(product.getOwnerUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该商品");
        }
    }

    /**
     * 尝试同步商品到 RAG 服务。
     *
     * 设计原则：
     * 1. 商品主流程以 MySQL 写入成功为准
     * 2. RAG 同步失败不应该阻断商品新增/修改
     * 3. 失败原因交给 ProductRagSyncService / 日志记录
     */
    private void syncProductToRagQuietly(Long productId) {
        // 异步执行，商品保存/修改不等待 RAG 同步完成
        ragSyncAsyncService.syncProductAsync(productId);
    }
    /**
     * 尝试从 Qdrant 删除商品 point。
     *
     * 删除失败时不阻断主流程，但会记录日志。
     */
    private void deleteProductFromRagQuietly(Long productId) {
        try {
            RagSyncResponse response = ragSyncClient.deleteProduct(productId);
            if (!Boolean.TRUE.equals(response.getSuccess())) {
                log.warn("商品 RAG 删除失败，productId={}, message={}", productId, response.getMessage());
            }
        } catch (Exception e) {
            log.warn("商品 RAG 删除异常，productId={}", productId, e);
        }
    }
}