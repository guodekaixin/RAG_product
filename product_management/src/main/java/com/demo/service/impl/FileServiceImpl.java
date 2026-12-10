package com.demo.service.impl;

import com.demo.common.ResultCode;
import com.demo.exception.BusinessException;
import com.demo.service.FileService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * 文件上传服务实现类
 */
@Service
public class FileServiceImpl implements FileService {

    @Value("${file.upload-path}")
    private String uploadPath;

    @Override
    public String uploadFile(MultipartFile file) {
        // 1. 检查文件是否为空
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上传文件不能为空");
        }

        // 2. 校验文件大小：图片 5MB，视频 50MB
        long maxSize = 5 * 1024 * 1024;

        // 3. 校验文件类型（白名单）
        String originalFilename = file.getOriginalFilename();
        if (!StringUtils.hasText(originalFilename)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件名无效");
        }

        // 允许的文件扩展名
        String[] allowedExtensions = {".jpg", ".jpeg", ".png", ".gif", ".webp", ".pdf", ".doc", ".docx", ".mp4", ".webm", ".mov"};
        String suffix = getFileExtension(originalFilename);
        if (".mp4".equals(suffix) || ".webm".equals(suffix) || ".mov".equals(suffix)) {
            maxSize = 50 * 1024 * 1024;
        }
        if (file.getSize() > maxSize) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件大小超出限制（图片5MB/视频50MB）");
        }

        boolean isAllowed = false;
        for (String allowed : allowedExtensions) {
            if (allowed.equalsIgnoreCase(suffix)) {
                isAllowed = true;
                break;
            }
        }

        if (!isAllowed) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的文件类型：" + suffix);
        }

        // 4. 生成唯一文件名（防止重名覆盖）
        String newFileName = UUID.randomUUID().toString() + suffix;

        // 5. 创建上传目录（如果不存在），使用绝对路径避免落到 Tomcat work 目录
        File dir = new File(uploadPath).getAbsoluteFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 6. 保存文件到本地磁盘
        File targetFile = new File(dir, newFileName);

        try {
            file.transferTo(targetFile);
        } catch (IOException e) {
            throw new BusinessException(ResultCode.ERROR, "文件上传失败：" + e.getMessage());
        }

        // 7. 返回文件访问 URL（前端经 /api 代理访问）
        return "/api/uploads/" + newFileName;
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename.contains(".")) {
            return filename.substring(filename.lastIndexOf(".")).toLowerCase();
        }
        return "";
    }
}
