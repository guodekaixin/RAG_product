package com.demo.utils;

import com.demo.common.ResultCode;
import com.demo.common.RoleCode;
import com.demo.exception.BusinessException;

/**
 * 权限工具类
 *
 * 说明：
 * 1. 这个类专门负责做“角色判断”
 * 2. 当前阶段只实现最简单的一条规则：必须是 ADMIN 才允许执行后台写操作
 * 3. 以后如果扩展成多角色、多权限点，可以继续在这里扩展
 */
public class PermissionUtils {

    /**
     * 要求当前用户必须是管理员
     *
     * 作用：
     * 1. 如果当前没有角色信息，说明用户未登录或 token 上下文不完整
     * 2. 如果当前角色不是 ADMIN，说明没有权限执行该操作
     */
    public static void requireAdmin() {
        String roleCode = UserContext.getRoleCode();

        if (roleCode == null || roleCode.isBlank()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "未登录，请先登录");
        }

        if (!RoleCode.ADMIN.name().equals(roleCode)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前用户无权执行该操作");
        }
    }
}