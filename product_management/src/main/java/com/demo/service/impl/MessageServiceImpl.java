package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.demo.common.ResultCode;
import com.demo.entity.Message;
import com.demo.entity.User;
import com.demo.exception.BusinessException;
import com.demo.mapper.MessageMapper;
import com.demo.mapper.ProductMapper;
import com.demo.mapper.UserMapper;
import com.demo.service.MessageService;
import com.demo.vo.ConversationVO;
import com.demo.vo.MessageVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;

    public MessageServiceImpl(MessageMapper messageMapper, UserMapper userMapper, ProductMapper productMapper) {
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.productMapper = productMapper;
    }

    @Override
    public void send(Long fromUserId, Long toUserId, String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "消息内容不能为空");
        }
        if (toUserId == null || toUserId.equals(fromUserId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "接收人无效");
        }
        Message m = new Message();
        m.setFromUserId(fromUserId);
        m.setToUserId(toUserId);
        m.setContent(content.trim());
        m.setIsRead(0);
        m.setCreateTime(LocalDateTime.now());
        m.setDeleted(0);
        messageMapper.insert(m);
    }

    @Override
    public List<ConversationVO> conversations(Long userId) {
        List<Message> all = messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .and(w -> w.eq(Message::getFromUserId, userId).or().eq(Message::getToUserId, userId))
                .eq(Message::getDeleted, 0)
                .orderByDesc(Message::getCreateTime));

        Map<Long, ConversationVO> map = new LinkedHashMap<>();
        for (Message m : all) {
            Long peer = m.getFromUserId().equals(userId) ? m.getToUserId() : m.getFromUserId();
            ConversationVO c = map.get(peer);
            if (c == null) {
                c = new ConversationVO();
                c.setPeerId(peer);
                c.setPeerName(nickname(peer));
                c.setLastContent(m.getContent());
                c.setLastTime(m.getCreateTime());
                c.setUnread(0L);
                map.put(peer, c);
            }
            if (m.getToUserId().equals(userId) && Integer.valueOf(0).equals(m.getIsRead())) {
                c.setUnread(c.getUnread() + 1);
            }
        }
        return new ArrayList<>(map.values());
    }

    @Override
    public List<MessageVO> pageWith(Long userId, Long peerId) {
        List<Message> list = messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .and(w -> w.and(x -> x.eq(Message::getFromUserId, userId).eq(Message::getToUserId, peerId))
                        .or(x -> x.eq(Message::getFromUserId, peerId).eq(Message::getToUserId, userId)))
                .eq(Message::getDeleted, 0)
                .orderByAsc(Message::getCreateTime)
                .last("limit 100"));
        List<MessageVO> out = new ArrayList<>();
        for (Message m : list) {
            MessageVO vo = new MessageVO();
            vo.setId(m.getId());
            vo.setFromUserId(m.getFromUserId());
            vo.setFromName(nickname(m.getFromUserId()));
            vo.setToUserId(m.getToUserId());
            vo.setContent(m.getContent());
            vo.setIsRead(m.getIsRead());
            vo.setCreateTime(m.getCreateTime());
            out.add(vo);
        }
        return out;
    }

    @Override
    public void markRead(Long userId, Long peerId) {
        messageMapper.update(null, new UpdateWrapper<Message>()
                .eq("to_user_id", userId)
                .eq("from_user_id", peerId)
                .eq("is_read", 0)
                .set("is_read", 1));
    }

    @Override
    public Long unreadCount(Long userId) {
        return messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getToUserId, userId)
                .eq(Message::getIsRead, 0)
                .eq(Message::getDeleted, 0));
    }

    @Override
    public List<Map<String, Object>> users(Long userId) {
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                .ne(User::getId, userId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("name", StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername());
            out.add(m);
        }
        return out;
    }

    @Override
    public Map<String, Object> openSession(Long userId, Long productId) {
        com.demo.entity.Product product = productMapper.selectById(productId);
        if (product == null || Integer.valueOf(1).equals(product.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        Long ownerId = product.getOwnerUserId();
        if (ownerId == null) {
            throw new BusinessException(ResultCode.ERROR, "该商品暂无卖家信息");
        }
        if (ownerId.equals(userId)) {
            throw new BusinessException(ResultCode.ERROR, "不能和自己发起会话");
        }
        Map<String, Object> out = new HashMap<>();
        out.put("peerId", ownerId);
        out.put("peerName", nickname(ownerId));
        out.put("productId", productId);
        out.put("productName", product.getName());
        return out;
    }

    private String nickname(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) return "用户" + userId;
        return StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername();
    }
}
