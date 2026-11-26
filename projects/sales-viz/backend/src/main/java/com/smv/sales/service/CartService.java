package com.smv.sales.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smv.sales.dto.CartDTO;
import com.smv.sales.entity.Cart;

import java.util.List;
import java.util.Map;

/**
 * 购物车服务
 */
public interface CartService extends IService<Cart> {

    List<Map<String, Object>> listByUser(Long userId);

    void add(Long userId, CartDTO dto);

    void updateQuantity(Long userId, Long cartId, Integer quantity);

    void remove(Long userId, Long cartId);

    void clear(Long userId);

    long countByUser(Long userId);
}
