package com.miaoqu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.miaoqu.entity.Orders;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单数据访问接口
 */
@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {
}
