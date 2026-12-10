package com.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.entity.Product;
import com.demo.vo.ProductVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {
    //里面有的sql插入代码都是mybatis-plus自动生成的
    //联表查询,商品和分类表的多条件查询,返回vo体
    Page<ProductVO> selectProductPage(Page<ProductVO> page,
                                      @Param("name") String name,
                                      @Param("status") Integer status,
                                      @Param("categoryId") Long categoryId,
                                      @Param("ownerUserId") Long ownerUserId);
    //查询商品详情,返回vo体
    ProductVO selectProductDetailById(@Param("id") Long id);

    // 热门商品（按浏览量）
    List<ProductVO> selectHotProducts(@Param("limit") int limit);
}
