package com.demo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录成功返回对象
 *
 * 说明：
 * 1. 这个类不是数据库实体类
 * 2. 它专门用于“登录成功后返回给前端”
 * 3. 现在除了 token，还会把角色编码一起返回
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    /**
     * JWT token
     */
    private String token;

    /**
     * 当前登录用户 id
     */
    private Long userId;

    /**
     * 当前登录用户名
     */
    private String username;

    /**
     * 当前登录用户昵称
     */
    private String nickname;

    /**
     * 当前登录用户角色编码
     */
    private String roleCode;
}