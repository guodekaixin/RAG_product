package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.common.ResultCode;
import com.demo.entity.Category;
import com.demo.entity.Product;
import com.demo.exception.BusinessException;
import com.demo.mapper.CategoryMapper;
import com.demo.mapper.ProductMapper;
import com.demo.service.CategoryService;
import com.demo.utils.PermissionUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import com.demo.service.ProductRagPrepareService;
import java.util.List;
import com.demo.service.ProductRagSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import static com.demo.common.CacheNames.*;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;
    private final ProductRagPrepareService productRagPrepareService;
    private static final Logger log = LoggerFactory.getLogger(CategoryServiceImpl.class);
    private final ProductRagSyncService productRagSyncService;

    public CategoryServiceImpl(CategoryMapper categoryMapper,
                               ProductMapper productMapper,
                               ProductRagPrepareService productRagPrepareService,
                               ProductRagSyncService productRagSyncService) {
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.productRagPrepareService = productRagPrepareService;
        this.productRagSyncService = productRagSyncService;
    }

    /**
     * 查询分类列表
     *
     * 说明：
     * 1. 分类列表适合做读缓存，因为查询频率高、变更频率低
     * 2. 把 name 和 status 组合进 key，避免不同查询条件共用同一个缓存
     * 3. 只有查询方法使用 @Cacheable，不能在这里写缓存删除
     */
    @Cacheable(
            cacheNames = CATEGORY_LIST,
            key = "#name + ':' + #status"
    )
    public List<Category> list(String name, Integer status) {
        // 创建条件构造器，用于按名称和状态动态查询分类列表
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(name), Category::getName, name)
                .eq(status != null, Category::getStatus, status)
                .orderByAsc(Category::getSort)
                .orderByDesc(Category::getId);

        // 返回符合条件的分类列表数据
        return categoryMapper.selectList(queryWrapper);
    }

    /**
     * 根据 id 查询分类
     *
     * 如果分类不存在，抛出 404 业务异常
     */
    public Category getById(long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        return category;
    }

    /**
     * 新增分类
     *
     * 如果新增失败，抛出 500 业务异常
     */
    @Caching(evict = {
            // 分类列表发生变化后，原有分类列表缓存全部失效
            @CacheEvict(cacheNames = CATEGORY_LIST, allEntries = true),
            // 商品详情里带有 categoryName，分类变化后详情缓存也会过期
            @CacheEvict(cacheNames = PRODUCT_DETAIL, allEntries = true),
            // 商品分页列表里也带有 categoryName，分类变化后分页缓存也会过期
            @CacheEvict(cacheNames = PRODUCT_PAGE, allEntries = true)
    })
    public void save(Category category) {
        PermissionUtils.requireAdmin();
        int rows = categoryMapper.insert(category);
        if (rows <= 0) {
            throw new BusinessException(ResultCode.ERROR, "新增分类失败");
        }
    }

    /**
     * 修改分类
     *
     * 修改前先校验分类是否存在。
     * 如果修改失败，抛出 500 业务异常。
     */
    @Caching(evict = {
            // 分类列表发生变化后，原有分类列表缓存全部失效
            @CacheEvict(cacheNames = CATEGORY_LIST, allEntries = true),
            // 商品详情里带有 categoryName，分类变化后详情缓存也会过期
            @CacheEvict(cacheNames = PRODUCT_DETAIL, allEntries = true),
            // 商品分页列表里也带有 categoryName，分类变化后分页缓存也会过期
            @CacheEvict(cacheNames = PRODUCT_PAGE, allEntries = true)
    })
    public void updateById(Category category) {
        PermissionUtils.requireAdmin();
        getById(category.getId());

        int rows = categoryMapper.updateById(category);
        if (rows <= 0) {
            throw new BusinessException(ResultCode.ERROR, "修改分类失败");
        }
        // 分类名称或状态变化后，该分类下所有商品的标准文档都可能变化。
        List<Long> productIds = productRagPrepareService.prepareProductsByCategory(category.getId());
        syncProductsToRagQuietly(productIds);
    }

    /**
     * 删除分类
     *
     * 删除前需要做两层校验：
     * 1. 先确认分类本身存在
     * 2. 再确认该分类下没有商品
     *
     * 如果该分类下还有商品，则抛出 409 冲突异常
     */
    @Caching(evict = {
            // 分类列表发生变化后，原有分类列表缓存全部失效
            @CacheEvict(cacheNames = CATEGORY_LIST, allEntries = true),
            // 商品详情里带有 categoryName，分类变化后详情缓存也会过期
            @CacheEvict(cacheNames = PRODUCT_DETAIL, allEntries = true),
            // 商品分页列表里也带有 categoryName，分类变化后分页缓存也会过期
            @CacheEvict(cacheNames = PRODUCT_PAGE, allEntries = true)
    })
    public void removeById(long id) {
        PermissionUtils.requireAdmin();
        getById(id);

        LambdaQueryWrapper<Product> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Product::getCategoryId, id);

        Long count = productMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该分类下还有商品，不能删除");
        }

        int rows = categoryMapper.deleteById(id);
        if (rows <= 0) {
            throw new BusinessException(ResultCode.ERROR, "删除分类失败");
        }
    }
    /**
     * 尝试同步分类下的商品到 Qdrant。
     *
     * 设计原则：
     * 1. 分类修改主流程以 MySQL 修改成功为准
     * 2. 某个商品同步失败，不影响其他商品继续同步
     */
    private void syncProductsToRagQuietly(List<Long> productIds) {
        for (Long productId : productIds) {
            try {
                productRagSyncService.syncProduct(productId);
            } catch (Exception e) {
                log.warn("分类变更后商品 RAG 同步异常，productId={}", productId, e);
            }
        }
    }
}
