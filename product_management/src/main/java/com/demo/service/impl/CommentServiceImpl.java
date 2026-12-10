package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.ResultCode;
import com.demo.entity.Comment;
import com.demo.entity.Order;
import com.demo.entity.User;
import com.demo.exception.BusinessException;
import com.demo.mapper.CommentMapper;
import com.demo.mapper.OrderMapper;
import com.demo.mapper.UserMapper;
import com.demo.service.CommentService;
import com.demo.service.NotificationService;
import com.demo.vo.CommentVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CommentServiceImpl implements CommentService {

    private final CommentMapper commentMapper;
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;
    private final NotificationService notificationService;

    public CommentServiceImpl(CommentMapper commentMapper, UserMapper userMapper,
                              OrderMapper orderMapper, NotificationService notificationService) {
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
        this.notificationService = notificationService;
    }

    @Override
    public void add(Long userId, Long productId, String content, Long parentId, Integer rating) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评价内容不能为空");
        }
        boolean isReply = parentId != null && parentId > 0;
        if (!isReply) {
            Long completed = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                    .eq(Order::getUserId, userId)
                    .eq(Order::getProductId, productId)
                    .eq(Order::getStatus, 3)
                    .eq(Order::getDeleted, 0));
            if (completed == null || completed == 0) {
                throw new BusinessException(ResultCode.ERROR, "完成订单后才能评价");
            }
        }
        Comment c = new Comment();
        c.setProductId(productId);
        c.setUserId(userId);
        c.setContent(content.trim());
        c.setRating(rating == null ? 5 : Math.max(1, Math.min(5, rating)));
        c.setParentId(parentId == null ? 0L : parentId);
        c.setLikeCount(0);
        c.setStatus(0);
        c.setDeleted(0);
        c.setCreateTime(LocalDateTime.now());
        c.setUpdateTime(LocalDateTime.now());
        commentMapper.insert(c);
        if (parentId != null && parentId > 0) {
            Comment parent = commentMapper.selectById(parentId);
            if (parent != null && !parent.getUserId().equals(userId)) {
                notificationService.create(parent.getUserId(), "收到新回复", "有人回复了你的评价：" + c.getContent());
            }
        }
    }

    @Override
    public Page<CommentVO> pageByProduct(Long productId, long pageNum, long pageSize) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        commentMapper.selectPage(page, new LambdaQueryWrapper<Comment>()
                .eq(Comment::getProductId, productId)
                .eq(Comment::getDeleted, 0)
                .eq(Comment::getStatus, 0)
                .orderByDesc(Comment::getCreateTime));

        Page<CommentVO> out = new Page<>(pageNum, pageSize);
        out.setTotal(page.getTotal());
        List<CommentVO> items = new ArrayList<>();
        for (Comment c : page.getRecords()) {
            CommentVO vo = new CommentVO();
            vo.setId(c.getId());
            vo.setProductId(c.getProductId());
            vo.setUserId(c.getUserId());
            vo.setContent(c.getContent());
            vo.setRating(c.getRating());
            vo.setParentId(c.getParentId());
            vo.setLikeCount(c.getLikeCount());
            vo.setCreateTime(c.getCreateTime());
            User u = userMapper.selectById(c.getUserId());
            vo.setUserName(u == null ? "匿名用户" : (StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername()));
            items.add(vo);
        }
        out.setRecords(items);
        return out;
    }

    @Override
    public void delete(Long userId, String roleCode, Long commentId) {
        Comment c = commentMapper.selectById(commentId);
        if (c == null || Integer.valueOf(1).equals(c.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评价不存在");
        }
        boolean admin = "ADMIN".equalsIgnoreCase(roleCode);
        if (!userId.equals(c.getUserId()) && !admin) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权删除该评价");
        }
        Comment update = new Comment();
        update.setId(commentId);
        update.setDeleted(1);
        update.setStatus(1);
        commentMapper.updateById(update);
    }
}
