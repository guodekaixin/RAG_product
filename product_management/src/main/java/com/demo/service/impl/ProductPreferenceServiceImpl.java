package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.common.ResultCode;
import com.demo.dto.PreferenceItem;
import com.demo.entity.Interaction;
import com.demo.entity.Product;
import com.demo.entity.ProductBrowseHistory;
import com.demo.exception.BusinessException;
import com.demo.mapper.InteractionMapper;
import com.demo.mapper.ProductBrowseHistoryMapper;
import com.demo.mapper.ProductMapper;
import com.demo.service.ProductPreferenceService;
import com.demo.service.ProductService;
import com.demo.vo.ProductVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProductPreferenceServiceImpl implements ProductPreferenceService {

    private static final Set<String> TYPES = Set.of("WANT", "COLLECT", "LIKE");

    private final ProductBrowseHistoryMapper browseMapper;
    private final InteractionMapper interactionMapper;
    private final ProductMapper productMapper;
    private final ProductService productService;

    public ProductPreferenceServiceImpl(ProductBrowseHistoryMapper browseMapper,
                                        InteractionMapper interactionMapper,
                                        ProductMapper productMapper,
                                        ProductService productService) {
        this.browseMapper = browseMapper;
        this.interactionMapper = interactionMapper;
        this.productMapper = productMapper;
        this.productService = productService;
    }

    @Override
    public void recordBrowse(Long userId, Long productId) {
        ProductBrowseHistory h = new ProductBrowseHistory();
        h.setUserId(userId);
        h.setProductId(productId);
        h.setBrowseTime(LocalDateTime.now());
        h.setDeleted(0);
        browseMapper.insert(h);
        productMapper.update(null, new UpdateWrapper<Product>()
                .eq("id", productId).setSql("view_count = view_count + 1"));
    }

    @Override
    public Page<PreferenceItem> pageBrowse(Long userId, long pageNum, long pageSize) {
        LambdaQueryWrapper<ProductBrowseHistory> w = new LambdaQueryWrapper<ProductBrowseHistory>()
                .eq(ProductBrowseHistory::getUserId, userId)
                .eq(ProductBrowseHistory::getDeleted, 0)
                .orderByDesc(ProductBrowseHistory::getBrowseTime);
        Page<ProductBrowseHistory> p = new Page<>(pageNum, pageSize);
        browseMapper.selectPage(p, w);

        Page<PreferenceItem> out = new Page<>(pageNum, pageSize);
        out.setTotal(p.getTotal());
        List<PreferenceItem> items = new ArrayList<>();
        for (ProductBrowseHistory h : p.getRecords()) {
            PreferenceItem it = toItem(h.getProductId(), h.getBrowseTime(), null);
            if (it != null) {
                items.add(it);
            }
        }
        out.setRecords(items);
        return out;
    }

    @Override
    public Map<String, Object> toggle(Long userId, Long productId, String type) {
        String t = normalize(type);
        Interaction existing = findActive(userId, productId, t);
        boolean active;
        int delta;
        if (existing != null) {
            existing.setDeleted(1);
            interactionMapper.updateById(existing);
            active = false;
            delta = -1;
        } else {
            Interaction it = new Interaction();
            it.setUserId(userId);
            it.setProductId(productId);
            it.setType(t);
            it.setCreateTime(LocalDateTime.now());
            it.setDeleted(0);
            interactionMapper.insert(it);
            active = true;
            delta = 1;
        }
        incrCount(productId, t, delta);

        Product product = productMapper.selectById(productId);
        Map<String, Object> res = new HashMap<>();
        res.put("active", active);
        res.put("type", t);
        res.put("count", countOf(product, t));
        return res;
    }

    @Override
    public void remove(Long userId, Long productId, String type) {
        String t = normalize(type);
        Interaction existing = findActive(userId, productId, t);
        if (existing != null) {
            existing.setDeleted(1);
            interactionMapper.updateById(existing);
            incrCount(productId, t, -1);
        }
    }

    @Override
    public Page<PreferenceItem> pageInteractions(Long userId, String type, long pageNum, long pageSize) {
        String t = normalize(type);
        LambdaQueryWrapper<Interaction> w = new LambdaQueryWrapper<Interaction>()
                .eq(Interaction::getUserId, userId)
                .eq(Interaction::getType, t)
                .eq(Interaction::getDeleted, 0)
                .orderByDesc(Interaction::getCreateTime);
        Page<Interaction> p = new Page<>(pageNum, pageSize);
        interactionMapper.selectPage(p, w);

        Page<PreferenceItem> out = new Page<>(pageNum, pageSize);
        out.setTotal(p.getTotal());
        List<PreferenceItem> items = new ArrayList<>();
        for (Interaction it : p.getRecords()) {
            PreferenceItem item = toItem(it.getProductId(), it.getCreateTime(), it.getType());
            if (item != null) {
                items.add(item);
            }
        }
        out.setRecords(items);
        return out;
    }

    @Override
    public Map<String, Boolean> status(Long userId, Long productId) {
        List<Interaction> list = interactionMapper.selectList(new LambdaQueryWrapper<Interaction>()
                .eq(Interaction::getUserId, userId)
                .eq(Interaction::getProductId, productId)
                .eq(Interaction::getDeleted, 0));
        Map<String, Boolean> res = new HashMap<>();
        res.put("want", false);
        res.put("collected", false);
        res.put("liked", false);
        for (Interaction it : list) {
            String t = it.getType();
            if ("WANT".equals(t)) res.put("want", true);
            else if ("COLLECT".equals(t)) res.put("collected", true);
            else if ("LIKE".equals(t)) res.put("liked", true);
        }
        return res;
    }

    private Interaction findActive(Long userId, Long productId, String type) {
        return interactionMapper.selectOne(new LambdaQueryWrapper<Interaction>()
                .eq(Interaction::getUserId, userId)
                .eq(Interaction::getProductId, productId)
                .eq(Interaction::getType, type)
                .eq(Interaction::getDeleted, 0)
                .last("limit 1"));
    }

    private String normalize(String type) {
        String t = type == null ? "" : type.toUpperCase();
        if (!TYPES.contains(t)) {
            throw new BusinessException(ResultCode.ERROR, "非法互动类型：" + type);
        }
        return t;
    }

    private void incrCount(Long productId, String type, int delta) {
        String col = "LIKE".equals(type) ? "like_count"
                : "WANT".equals(type) ? "want_count" : "collect_count";
        productMapper.update(null, new UpdateWrapper<Product>()
                .eq("id", productId)
                .setSql(col + " = GREATEST(" + col + " + (" + delta + "), 0)"));
    }

    private Integer countOf(Product p, String type) {
        if (p == null) return 0;
        if ("WANT".equals(type)) return p.getWantCount() == null ? 0 : p.getWantCount();
        if ("COLLECT".equals(type)) return p.getCollectCount() == null ? 0 : p.getCollectCount();
        return p.getLikeCount() == null ? 0 : p.getLikeCount();
    }

    private PreferenceItem toItem(Long productId, LocalDateTime time, String type) {
        try {
            ProductVO vo = productService.getDetailById(productId);
            PreferenceItem item = new PreferenceItem();
            item.setProductId(productId);
            item.setProduct(vo);
            item.setTime(time);
            item.setType(type);
            return item;
        } catch (Exception e) {
            return null;
        }
    }
}
