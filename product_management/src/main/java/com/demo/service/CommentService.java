package com.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.vo.CommentVO;

public interface CommentService {

    void add(Long userId, Long productId, String content, Long parentId, Integer rating);

    Page<CommentVO> pageByProduct(Long productId, long pageNum, long pageSize);

    void delete(Long userId, String roleCode, Long commentId);
}
