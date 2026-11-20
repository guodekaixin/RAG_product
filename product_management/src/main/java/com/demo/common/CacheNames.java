package com.demo.common;

/**
 * 缓存名称常量类
 * 
 * 作用：
 * 1. 统一管理所有缓存空间的名称，避免在代码中硬编码字符串
 * 2. 提高代码可维护性，修改缓存名时只需改一处
 * 3. 防止手写字符串出错（如拼写错误导致缓存不生效）
 */
public final class CacheNames {

    // 私有构造器，防止被实例化
    private CacheNames() {
    }

    /**
     * 分类列表缓存
     * 用于存储按条件查询的分类列表数据
     */
    public static final String CATEGORY_LIST = "categoryList";

    /**
     * 商品详情缓存
     * 用于存储单个商品的详细信息（包含分类名称等关联数据）
     */
    public static final String PRODUCT_DETAIL = "productDetail";

    /**
     * 商品分页列表缓存
     * 用于存储按页码、页大小和筛选条件组合出来的商品分页结果
     */
    public static final String PRODUCT_PAGE = "productPage";
}