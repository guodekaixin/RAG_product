package com.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.entity.DynamicPost;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DynamicPostMapper extends BaseMapper<DynamicPost> {
}
