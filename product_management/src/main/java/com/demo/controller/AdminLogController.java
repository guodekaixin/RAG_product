package com.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.Result;
import com.demo.entity.OperateLog;
import com.demo.mapper.OperateLogMapper;
import com.demo.utils.PermissionUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/logs")
public class AdminLogController {

    private final OperateLogMapper operateLogMapper;

    public AdminLogController(OperateLogMapper operateLogMapper) {
        this.operateLogMapper = operateLogMapper;
    }

    @GetMapping("/page")
    public Result<Page<OperateLog>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "20") long pageSize) {
        PermissionUtils.requireAdmin();
        Page<OperateLog> page = new Page<>(pageNum, pageSize);
        operateLogMapper.selectPage(page, new LambdaQueryWrapper<OperateLog>()
                .orderByDesc(OperateLog::getId));
        return Result.success(page);
    }
}
