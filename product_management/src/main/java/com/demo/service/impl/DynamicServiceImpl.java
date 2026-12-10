package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.ResultCode;
import com.demo.entity.DynamicComment;
import com.demo.entity.DynamicInteraction;
import com.demo.entity.DynamicPost;
import com.demo.entity.User;
import com.demo.exception.BusinessException;
import com.demo.mapper.DynamicCommentMapper;
import com.demo.mapper.DynamicInteractionMapper;
import com.demo.mapper.DynamicPostMapper;
import com.demo.mapper.UserMapper;
import com.demo.service.DynamicService;
import com.demo.vo.DynamicCommentVO;
import com.demo.vo.DynamicPostVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class DynamicServiceImpl implements DynamicService {

    private final DynamicPostMapper postMapper;
    private final DynamicCommentMapper commentMapper;
    private final DynamicInteractionMapper interactionMapper;
    private final UserMapper userMapper;

    public DynamicServiceImpl(DynamicPostMapper postMapper,
                              DynamicCommentMapper commentMapper,
                              DynamicInteractionMapper interactionMapper,
                              UserMapper userMapper) {
        this.postMapper = postMapper;
        this.commentMapper = commentMapper;
        this.interactionMapper = interactionMapper;
        this.userMapper = userMapper;
    }

    @Override
    public void createPost(Long userId, String content, String images, String videoUrl) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "动态内容不能为空");
        }
        DynamicPost post = new DynamicPost();
        post.setUserId(userId);
        post.setContent(content.trim());
        post.setImages(images);
        post.setVideoUrl(videoUrl);
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setDeleted(0);
        post.setCreateTime(LocalDateTime.now());
        post.setUpdateTime(LocalDateTime.now());
        postMapper.insert(post);
    }

    @Override
    public void updatePost(Long userId, String roleCode, Long postId, String content, String images, String videoUrl) {
        DynamicPost post = postMapper.selectById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "动态不存在");
        }
        boolean admin = "ADMIN".equalsIgnoreCase(roleCode);
        if (!admin && !userId.equals(post.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能编辑自己的动态");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "动态内容不能为空");
        }
        post.setContent(content.trim());
        post.setImages(images);
        post.setVideoUrl(videoUrl);
        post.setUpdateTime(LocalDateTime.now());
        postMapper.updateById(post);
    }

    @Override
    public Page<DynamicPostVO> pageMyPosts(Long userId, long pageNum, long pageSize) {
        Page<DynamicPost> page = new Page<>(pageNum, pageSize);
        postMapper.selectPage(page, new LambdaQueryWrapper<DynamicPost>()
                .eq(DynamicPost::getUserId, userId)
                .eq(DynamicPost::getDeleted, 0)
                .orderByDesc(DynamicPost::getCreateTime));
        return toVOPage(page, pageNum, pageSize, userId);
    }

    @Override
    public Page<DynamicPostVO> pagePosts(Long userId, long pageNum, long pageSize) {
        Page<DynamicPost> page = new Page<>(pageNum, pageSize);
        postMapper.selectPage(page, new LambdaQueryWrapper<DynamicPost>()
                .eq(DynamicPost::getDeleted, 0)
                .orderByDesc(DynamicPost::getCreateTime));
        return toVOPage(page, pageNum, pageSize, userId);
    }

    private Page<DynamicPostVO> toVOPage(Page<DynamicPost> page, long pageNum, long pageSize, Long viewerId) {
        Page<DynamicPostVO> out = new Page<>(pageNum, pageSize);
        out.setTotal(page.getTotal());
        List<DynamicPostVO> items = new ArrayList<>();
        for (DynamicPost p : page.getRecords()) {
            DynamicPostVO vo = new DynamicPostVO();
            vo.setId(p.getId());
            vo.setUserId(p.getUserId());
            vo.setUserName(nickname(p.getUserId()));
            vo.setContent(p.getContent());
            vo.setImages(p.getImages());
            vo.setVideoUrl(p.getVideoUrl());
            vo.setLikeCount(p.getLikeCount());
            vo.setCommentCount(p.getCommentCount());
            vo.setCreateTime(p.getCreateTime());
            vo.setLiked(liked(viewerId, p.getId()));
            items.add(vo);
        }
        out.setRecords(items);
        return out;
    }

    @Override
    public void deletePost(Long userId, String roleCode, Long postId) {
        DynamicPost post = postMapper.selectById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "动态不存在");
        }
        boolean admin = "ADMIN".equalsIgnoreCase(roleCode);
        if (!admin && !userId.equals(post.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权删除该动态");
        }
        DynamicPost update = new DynamicPost();
        update.setId(postId);
        update.setDeleted(1);
        postMapper.updateById(update);
    }

    @Override
    public Map<String, Object> toggleLike(Long userId, Long postId) {
        DynamicInteraction existing = interactionMapper.selectOne(new LambdaQueryWrapper<DynamicInteraction>()
                .eq(DynamicInteraction::getUserId, userId)
                .eq(DynamicInteraction::getPostId, postId)
                .eq(DynamicInteraction::getType, "LIKE")
                .eq(DynamicInteraction::getDeleted, 0)
                .last("limit 1"));
        boolean liked;
        int delta;
        if (existing != null) {
            existing.setDeleted(1);
            interactionMapper.updateById(existing);
            liked = false;
            delta = -1;
        } else {
            DynamicInteraction it = new DynamicInteraction();
            it.setUserId(userId);
            it.setPostId(postId);
            it.setType("LIKE");
            it.setCreateTime(LocalDateTime.now());
            it.setDeleted(0);
            interactionMapper.insert(it);
            liked = true;
            delta = 1;
        }
        postMapper.update(null, new UpdateWrapper<DynamicPost>()
                .eq("id", postId)
                .setSql("like_count = GREATEST(like_count + (" + delta + "), 0)"));
        DynamicPost p = postMapper.selectById(postId);
        Map<String, Object> res = new HashMap<>();
        res.put("liked", liked);
        res.put("count", p == null || p.getLikeCount() == null ? 0 : p.getLikeCount());
        return res;
    }

    @Override
    public void addComment(Long userId, Long postId, String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论内容不能为空");
        }
        DynamicComment c = new DynamicComment();
        c.setPostId(postId);
        c.setUserId(userId);
        c.setContent(content.trim());
        c.setCreateTime(LocalDateTime.now());
        c.setDeleted(0);
        commentMapper.insert(c);
        postMapper.update(null, new UpdateWrapper<DynamicPost>()
                .eq("id", postId)
                .setSql("comment_count = comment_count + 1"));
    }

    @Override
    public Page<DynamicCommentVO> pageComments(Long postId, long pageNum, long pageSize) {
        Page<DynamicComment> page = new Page<>(pageNum, pageSize);
        commentMapper.selectPage(page, new LambdaQueryWrapper<DynamicComment>()
                .eq(DynamicComment::getPostId, postId)
                .eq(DynamicComment::getDeleted, 0)
                .orderByAsc(DynamicComment::getCreateTime));
        Page<DynamicCommentVO> out = new Page<>(pageNum, pageSize);
        out.setTotal(page.getTotal());
        List<DynamicCommentVO> items = new ArrayList<>();
        for (DynamicComment c : page.getRecords()) {
            DynamicCommentVO vo = new DynamicCommentVO();
            vo.setId(c.getId());
            vo.setPostId(c.getPostId());
            vo.setUserId(c.getUserId());
            vo.setUserName(nickname(c.getUserId()));
            vo.setContent(c.getContent());
            vo.setCreateTime(c.getCreateTime());
            items.add(vo);
        }
        out.setRecords(items);
        return out;
    }

    private boolean liked(Long userId, Long postId) {
        if (userId == null) return false;
        return interactionMapper.selectCount(new LambdaQueryWrapper<DynamicInteraction>()
                .eq(DynamicInteraction::getUserId, userId)
                .eq(DynamicInteraction::getPostId, postId)
                .eq(DynamicInteraction::getType, "LIKE")
                .eq(DynamicInteraction::getDeleted, 0)) > 0;
    }

    private String nickname(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) return "匿名用户";
        return StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername();
    }
}
