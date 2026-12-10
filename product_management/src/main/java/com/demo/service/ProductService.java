package com.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.entity.Product;
import com.demo.vo.ProductVO;

/**
 * 商品业务逻辑服务接口
 */
public interface ProductService {

    Page<ProductVO> list(long pageNum, long pageSize, String name, Integer status, Long categoryId);

    ProductVO getDetailById(long id);

    Product getById(long id);

    void save(Product product);

    void removeById(long id);

    void updateById(Product product);
    Page<ProductVO> listMine(long pageNum, long pageSize, String name, Integer status, Long ownerUserId);

    void setStatus(long id, Integer status);

    java.util.List<ProductVO> listHot(int limit);
}
