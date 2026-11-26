package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.OrderItem;
import com.miaoqu.mapper.OrderItemMapper;
import com.miaoqu.service.OrderItemService;
import org.springframework.stereotype.Service;

/**
 * 订单明细业务实现类
 */
@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem> implements OrderItemService {
}
