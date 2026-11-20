package com.demo.utils;

/**
 * 当前登录用户上下文工具类
 *
 * 说明：
 * 1. 这个类用 ThreadLocal 保存“当前请求对应的登录用户信息”。
 * 2. 为什么要这样做：
 *    - 一个请求进来后，拦截器已经解析出了 token
 *    - 解析出了 userId 和 username
 *    - 后面的 Controller / Service 如果还想继续用这些信息，
 *      总不能层层传参，所以放到 ThreadLocal 最方便
 * 3. ThreadLocal 的特点：
 *    - 每个线程都有自己独立的数据副本
 *    - 当前请求线程能取到自己的 userId / username
 *    - 请求结束后必须 remove，避免线程复用导致脏数据
 */
public class UserContext {

    /**
     * 保存当前登录用户 id
     */
    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    /**
     * 保存当前登录用户名
     */
    private static final ThreadLocal<String> USERNAME_HOLDER = new ThreadLocal<>();

    /**
     * 保存当前登录用户角色编码
     */
    private static final ThreadLocal<String> ROLE_CODE_HOLDER = new ThreadLocal<>();

    /**
     * 保存当前登录用户 id
     */
    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    /**
     * 获取当前登录用户 id
     */
    public static Long getUserId() {
        return USER_ID_HOLDER.get();
    }

    /**
     * 保存当前登录用户名
     */
    public static void setUsername(String username) {
        USERNAME_HOLDER.set(username);
    }

    /**
     * 获取当前登录用户名
     */
    public static String getUsername() {
        return USERNAME_HOLDER.get();
    }

    /**
     * 保存当前登录用户角色编码
     */
    public static void setRoleCode(String roleCode) {
        ROLE_CODE_HOLDER.set(roleCode);
    }

    /**
     * 获取当前登录用户角色编码
     */
    public static String getRoleCode() {
        return ROLE_CODE_HOLDER.get();
    }

    /**
     * 请求结束后清理 ThreadLocal 数据
     *
     * 为什么必须清理：
     * 1. Spring Boot 服务器线程会复用
     * 2. 如果不 remove，下一个请求可能拿到上一个用户的数据
     * 3. 所以这是必须养成的习惯
     */
    public static void clear() {
        USER_ID_HOLDER.remove();
        USERNAME_HOLDER.remove();
        ROLE_CODE_HOLDER.remove();
    }

}