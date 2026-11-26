package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.entity.CartItem;
import com.example.cloudmall.entity.Product;
import com.example.cloudmall.mapper.CartItemMapper;
import com.example.cloudmall.mapper.ProductMapper;
import com.example.cloudmall.vo.CartItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;

    public List<CartItemVO> list(Long userId) {
        return cartItemMapper.listByUser(userId);
    }

    public void add(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new BizException("购买数量必须大于 0");
        }
        Product product = productMapper.selectById(productId);
        if (product == null || product.getStatus() == null || product.getStatus() != 1) {
            throw new BizException("商品不存在或已下架");
        }
        CartItem exist = cartItemMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getProductId, productId));
        if (exist != null) {
            exist.setQuantity(exist.getQuantity() + quantity);
            cartItemMapper.updateById(exist);
        } else {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(quantity);
            item.setChecked(1);
            cartItemMapper.insert(item);
        }
    }

    public void update(Long userId, Long id, Integer quantity, Integer checked) {
        CartItem item = cartItemMapper.selectById(id);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BizException("购物车记录不存在");
        }
        if (quantity != null) {
            if (quantity <= 0) {
                throw new BizException("购买数量必须大于 0");
            }
            item.setQuantity(quantity);
        }
        if (checked != null) {
            item.setChecked(checked);
        }
        cartItemMapper.updateById(item);
    }

    public void remove(Long userId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .in(CartItem::getId, ids));
    }

    public void checkAll(Long userId, Integer checked) {
        cartItemMapper.update(null, Wrappers.<CartItem>lambdaUpdate()
                .eq(CartItem::getUserId, userId)
                .set(CartItem::getChecked, checked));
    }

    public long count(Long userId) {
        Long count = cartItemMapper.selectCount(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getUserId, userId));
        return count == null ? 0 : count;
    }
}
