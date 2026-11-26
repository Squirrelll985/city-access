package com.smv.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smv.sales.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * OrderItem 数据访问层
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
}
