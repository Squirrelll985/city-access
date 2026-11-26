package com.smv.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smv.sales.entity.Orders;
import org.apache.ibatis.annotations.Mapper;

/**
 * Orders 数据访问层
 */
@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {
}
