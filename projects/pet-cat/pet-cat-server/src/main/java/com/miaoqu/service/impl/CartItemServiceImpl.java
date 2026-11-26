package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.CartItem;
import com.miaoqu.mapper.CartItemMapper;
import com.miaoqu.service.CartItemService;
import org.springframework.stereotype.Service;

/**
 * 购物车业务实现类
 */
@Service
public class CartItemServiceImpl extends ServiceImpl<CartItemMapper, CartItem> implements CartItemService {
}
