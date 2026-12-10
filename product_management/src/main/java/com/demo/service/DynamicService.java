package com.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.vo.DynamicCommentVO;
import com.demo.vo.DynamicPostVO;

import java.util.Map;

public interface DynamicService {

    void createPost(Long userId, String content, String images, String videoUrl);

    void updatePost(Long userId, String roleCode, Long postId, String content, String images, String videoUrl);

    Page<DynamicPostVO> pagePosts(Long userId, long pageNum, long pageSize);

    Page<DynamicPostVO> pageMyPosts(Long userId, long pageNum, long pageSize);

    void deletePost(Long userId, String roleCode, Long postId);

    Map<String, Object> toggleLike(Long userId, Long postId);

    void addComment(Long userId, Long postId, String content);

    Page<DynamicCommentVO> pageComments(Long postId, long pageNum, long pageSize);
}
