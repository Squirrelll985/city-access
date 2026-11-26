package com.smv.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smv.sales.entity.Cart;
import org.apache.ibatis.annotations.Mapper;

/**
 * Cart 数据访问层
 */
@Mapper
public interface CartMapper extends BaseMapper<Cart> {
}
