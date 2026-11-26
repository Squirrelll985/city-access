package com.smv.sales.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smv.sales.common.BizException;
import com.smv.sales.dto.CartDTO;
import com.smv.sales.entity.Cart;
import com.smv.sales.entity.Product;
import com.smv.sales.mapper.CartMapper;
import com.smv.sales.mapper.ProductMapper;
import com.smv.sales.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 购物车服务实现
 */
@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    private final ProductMapper productMapper;

    @Override
    public List<Map<String, Object>> listByUser(Long userId) {
        List<Cart> carts = this.list(Wrappers.<Cart>lambdaQuery()
                .eq(Cart::getUserId, userId)
                .orderByDesc(Cart::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Cart c : carts) {
            Product p = productMapper.selectById(c.getProductId());
            if (p == null) {
                continue;
            }
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getId());
            m.put("productId", p.getId());
            m.put("name", p.getName());
            m.put("brand", p.getBrand());
            m.put("spec", p.getSpec());
            m.put("image", p.getImage());
            m.put("price", p.getPrice());
            m.put("stock", p.getStock());
            m.put("quantity", c.getQuantity());
            m.put("checked", c.getChecked());
            m.put("subtotal", p.getPrice().multiply(BigDecimal.valueOf(c.getQuantity())));
            list.add(m);
        }
        return list;
    }

    @Override
    public void add(Long userId, CartDTO dto) {
        Product p = productMapper.selectById(dto.getProductId());
        if (p == null || p.getStatus() == 0) {
            throw new BizException("商品已下架");
        }
        int quantity = dto.getQuantity() == null ? 1 : dto.getQuantity();
        Cart exist = this.getOne(Wrappers.<Cart>lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getProductId, dto.getProductId()));
        if (exist != null) {
            exist.setQuantity(exist.getQuantity() + quantity);
            this.updateById(exist);
            return;
        }
        Cart cart = new Cart();
        cart.setUserId(userId);
        cart.setProductId(dto.getProductId());
        cart.setQuantity(quantity);
        cart.setChecked(1);
        cart.setCreateTime(LocalDateTime.now());
        this.save(cart);
    }

    @Override
    public void updateQuantity(Long userId, Long cartId, Integer quantity) {
        Cart cart = this.getById(cartId);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new BizException("购物车记录不存在");
        }
        if (quantity == null || quantity < 1) {
            throw new BizException("数量不能小于1");
        }
        cart.setQuantity(quantity);
        this.updateById(cart);
    }

    @Override
    public void remove(Long userId, Long cartId) {
        this.remove(Wrappers.<Cart>lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getId, cartId));
    }

    @Override
    public void clear(Long userId) {
        this.remove(Wrappers.<Cart>lambdaQuery().eq(Cart::getUserId, userId));
    }

    @Override
    public long countByUser(Long userId) {
        return this.count(Wrappers.<Cart>lambdaQuery().eq(Cart::getUserId, userId));
    }
}
