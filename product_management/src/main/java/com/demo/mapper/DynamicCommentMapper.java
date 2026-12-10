package com.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.entity.DynamicComment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DynamicCommentMapper extends BaseMapper<DynamicComment> {
}
