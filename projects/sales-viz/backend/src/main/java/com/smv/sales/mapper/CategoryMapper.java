package com.smv.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smv.sales.entity.Category;
import org.apache.ibatis.annotations.Mapper;

/**
 * Category 数据访问层
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
}
