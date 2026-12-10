package com.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.Result;
import com.demo.entity.User;
import com.demo.mapper.UserMapper;
import com.demo.utils.PermissionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 后台用户管理。
 */
@RestController
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserMapper userMapper;

    public AdminUserController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @GetMapping("/page")
    public Result<Page<User>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        PermissionUtils.requireAdmin();
        LambdaQueryWrapper<User> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(User::getUsername, keyword).or().like(User::getNickname, keyword));
        }
        w.orderByDesc(User::getId);
        Page<User> page = new Page<>(pageNum, pageSize);
        userMapper.selectPage(page, w);
        for (User u : page.getRecords()) {
            u.setPassword(null);
        }
        return Result.success(page);
    }

    @PutMapping("/{id}/status")
    public Result<String> setStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        PermissionUtils.requireAdmin();
        Integer status = body.get("status") == null ? null : Integer.valueOf(String.valueOf(body.get("status")));
        User u = new User();
        u.setId(id);
        u.setStatus(status);
        userMapper.updateById(u);
        return Result.success("用户状态已更新");
    }
}
