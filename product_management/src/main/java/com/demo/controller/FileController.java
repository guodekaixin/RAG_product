package com.demo.controller;

import com.demo.common.Result;
import com.demo.common.ResultCode;
import com.demo.exception.BusinessException;
import com.demo.service.FileService;
import com.demo.utils.PermissionUtils;
import com.demo.utils.UserContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件管理控制器
 */
@RestController
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * 上传文件
     *
     * 权限要求：仅管理员可上传
     */
    @PostMapping("/files/upload")
    public Result<String> upload(MultipartFile file) {
        // 登录用户均可上传（卖家发布商品需要）
        if (UserContext.getUserId() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }

        // 调用 Service 层处理业务逻辑
        String fileUrl = fileService.uploadFile(file);

        return Result.success(fileUrl);
    }
}
