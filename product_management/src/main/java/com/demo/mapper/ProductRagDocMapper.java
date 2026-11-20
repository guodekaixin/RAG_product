package com.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.entity.ProductRagDoc;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品 RAG 文档元数据 Mapper
 *
 * 作用：
 * 1. 提供 product_rag_doc 表的基础 CRUD 能力
 * 2. 当前阶段直接复用 MyBatis-Plus 的 BaseMapper 即可
 */
@Mapper
public interface ProductRagDocMapper extends BaseMapper<ProductRagDoc>{
}
