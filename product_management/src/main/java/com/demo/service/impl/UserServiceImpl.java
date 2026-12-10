package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.common.ResultCode;
import com.demo.common.RoleCode;
import com.demo.entity.User;
import com.demo.exception.BusinessException;
import com.demo.mapper.UserMapper;
import com.demo.service.UserService;
import com.demo.utils.JwtUtils;
import com.demo.vo.LoginRequest;
import com.demo.vo.LoginResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    private final JwtUtils jwtUtils;

    /**
     * 密码加密器
     *
     * 说明：
     * 1. 注册时用它把明文密码加密后再入库
     * 2. 登录时用它校验前端密码和数据库密文是否匹配
     */
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 构造注入
     */
    public UserServiceImpl(UserMapper userMapper, JwtUtils jwtUtils) {
        this.userMapper = userMapper;
        this.jwtUtils = jwtUtils;
    }

    /**
     * 用户注册
     *
     * 主要流程：
     * 1. 校验用户名是否已存在
     * 2. 处理手机号空字符串
     * 3. 对密码进行加密
     * 4. 插入数据库
     */
    public void register(User user) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, user.getUsername());

        Long count = userMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }

        if (!StringUtils.hasText(user.getPhone())) {
            user.setPhone(null);
        }

        // 注册用户默认只能是普通用户，不能让前端自己决定角色
        user.setRoleCode(RoleCode.USER.name());
        // 注册时绝不能明文存密码
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        int rows = userMapper.insert(user);
        if (rows <= 0) {
            throw new BusinessException(ResultCode.ERROR, "注册失败");
        }
    }

    /**
     * 用户登录
     *
     * 主要流程：
     * 1. 根据用户名查询用户
     * 2. 判断用户是否存在
     * 3. 判断用户是否被禁用
     * 4. 校验密码
     * 5. 生成 JWT token
     * 6. 返回登录结果对象
     */
    public LoginResponse login(LoginRequest loginRequest) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, loginRequest.getUsername());

        User user = userMapper.selectOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        if (user.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "该用户已被禁用");
        }

        boolean matches = passwordEncoder.matches(loginRequest.getPassword(), user.getPassword());
        if (!matches) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        // 登录成功后生成 token
        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRoleCode());
        // 把 token 和用户基础信息一起返回给前端
        return new LoginResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getRoleCode()
        );
    }
    /**
     * 获取当前登录用户信息
     *
     * 说明：
     * 1. 当前请求已经经过登录拦截器
     * 2. 拦截器已经把 userId 放进了 UserContext
     * 3. 这里直接取当前登录用户 id，再查数据库即可
     */
    public User getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }

        // 安全处理：返回给前端时，不把密码带出去
        user.setPassword(null);
        return user;
    }

    @Override
    public User updateProfile(Long userId, User patch) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (StringUtils.hasText(patch.getNickname())) {
            user.setNickname(patch.getNickname().trim());
        }
        if (patch.getPhone() != null) {
            user.setPhone(StringUtils.hasText(patch.getPhone()) ? patch.getPhone().trim() : null);
        }
        if (patch.getEmail() != null) {
            user.setEmail(StringUtils.hasText(patch.getEmail()) ? patch.getEmail().trim() : null);
        }
        if (patch.getAvatar() != null) {
            user.setAvatar(patch.getAvatar());
        }
        user.setUpdateTime(java.time.LocalDateTime.now());
        userMapper.updateById(user);
        user.setPassword(null);
        return user;
    }
}
