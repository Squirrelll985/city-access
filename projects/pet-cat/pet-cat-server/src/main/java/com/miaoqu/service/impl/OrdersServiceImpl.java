package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.Orders;
import com.miaoqu.mapper.OrdersMapper;
import com.miaoqu.service.OrdersService;
import org.springframework.stereotype.Service;

/**
 * 订单业务实现类
 */
@Service
public class OrdersServiceImpl extends ServiceImpl<OrdersMapper, Orders> implements OrdersService {
}
