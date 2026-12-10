package com.demo.service;

import com.demo.entity.User;
import com.demo.vo.LoginRequest;
import com.demo.vo.LoginResponse;

/**
 * 用户业务逻辑服务
 *
 * 说明：
 * 1. 负责用户注册
 * 2. 负责用户登录
 * 3. 负责密码加密和密码校验
 * 4. 负责登录成功后生成 JWT token
 */
public interface UserService {

    void register(User user);

    LoginResponse login(LoginRequest loginRequest);

    User getCurrentUser(Long userId);

    User updateProfile(Long userId, User patch);
}