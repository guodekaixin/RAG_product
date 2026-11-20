package com.demo.rag;

/**
 * RAG 文档可见范围常量
 *
 * 作用：
 * 1. 统一控制文档对不同角色的可见性
 * 2. 为后续权限过滤预留固定取值
 */
public final class RagVisibilityScope {

    private RagVisibilityScope() {
    }

    /**
     * 普通用户可见
     */
    public static final String PUBLIC = "PUBLIC";

    /**
     * 仅管理员可见
     */
    public static final String ADMIN_ONLY = "ADMIN_ONLY";
}