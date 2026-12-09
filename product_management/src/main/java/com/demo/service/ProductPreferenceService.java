package com.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.dto.PreferenceItem;

import java.util.Map;

/**
 * 商品偏好服务：浏览历史 + 想要/收藏/点赞。
 */
public interface ProductPreferenceService {

    void recordBrowse(Long userId, Long productId);

    Page<PreferenceItem> pageBrowse(Long userId, long pageNum, long pageSize);

    /**
     * 切换互动状态，返回 {active, count}。
     */
    Map<String, Object> toggle(Long userId, Long productId, String type);

    void remove(Long userId, Long productId, String type);

    Page<PreferenceItem> pageInteractions(Long userId, String type, long pageNum, long pageSize);

    /**
     * 某商品的当前用户互动状态：{want, collected, liked}。
     */
    Map<String, Boolean> status(Long userId, Long productId);
}
