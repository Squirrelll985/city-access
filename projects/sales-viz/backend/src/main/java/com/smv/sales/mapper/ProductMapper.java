package com.smv.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smv.sales.entity.Product;
import org.apache.ibatis.annotations.Mapper;

/**
 * Product 数据访问层
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
}
