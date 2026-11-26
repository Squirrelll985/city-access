package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 购物车数据访问接口
 */
@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {
}
