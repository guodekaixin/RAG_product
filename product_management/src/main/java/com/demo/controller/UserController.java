package com.demo.controller;

import com.demo.common.Result;
import com.demo.entity.User;
import com.demo.service.UserService;
import com.demo.vo.RegisterRequest;
import com.demo.vo.LoginRequest;
import com.demo.vo.LoginResponse;
import jakarta.validation.Valid;
import com.demo.utils.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户控制器
 *
 * 说明：
 * 1. 负责接收用户模块的 HTTP 请求
 * 2. 当前包含注册和登录接口
 */
@RestController
public class UserController {

    private final UserService userService;
    private final com.demo.service.CaptchaService captchaService;

    public UserController(UserService userService, com.demo.service.CaptchaService captchaService) {
        this.userService = userService;
        this.captchaService = captchaService;
    }

    /**
     * 用户注册接口
     */
    @PostMapping("/users/register")
    public Result<String> register(@Valid @RequestBody RegisterRequest request) {
        captchaService.verify(request.getCaptchaId(), request.getCaptchaCode());
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(request.getPassword());
        user.setNickname(request.getNickname());
        user.setPhone(request.getPhone());
        // 注册用户默认启用；角色由 service 固定为 USER
        user.setStatus(1);
        userService.register(user);
        return Result.success("注册成功");
    }

    /**
     * 用户登录接口
     *
     * 登录成功后返回：
     * 1. token
     * 2. userId
     * 3. username
     * 4. nickname
     */
    @PostMapping("/users/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        LoginResponse loginResponse = userService.login(loginRequest);
        return Result.success(loginResponse);
    }
    /**
     * 获取当前登录用户信息
     *
     * 使用方式：
     * 1. 前端登录成功后拿到 token
     * 2. 后续请求头带上 Authorization: Bearer token
     * 3. 拦截器解析 token 后，这里直接通过 UserContext 取当前用户 id
     */
    @GetMapping("/users/me")
    public Result<User> getCurrentUser() {
        Long userId = UserContext.getUserId();
        return Result.success(userService.getCurrentUser(userId));
    }

    /**
     * 更新个人资料（昵称/手机/邮箱/头像）
     */
    @PutMapping("/users/profile")
    public Result<User> updateProfile(@RequestBody User patch) {
        return Result.success(userService.updateProfile(UserContext.getUserId(), patch));
    }
}