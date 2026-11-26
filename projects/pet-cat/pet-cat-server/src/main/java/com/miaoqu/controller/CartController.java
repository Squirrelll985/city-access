package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.miaoqu.common.BizException;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CartItem;
import com.miaoqu.entity.Product;
import com.miaoqu.service.CartItemService;
import com.miaoqu.service.ProductService;
import com.miaoqu.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 购物车接口
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Autowired
    private CartItemService cartService;

    @Autowired
    private ProductService productService;

    /**
     * 购物车列表
     */
    @GetMapping("/list")
    public Result<List<CartItem>> list() {
        List<CartItem> items = cartService.list(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, UserContext.userId())
                .orderByDesc(CartItem::getId));
        if (items.isEmpty()) {
            return Result.success(items);
        }
        List<Long> ids = items.stream().map(CartItem::getProductId).distinct().collect(Collectors.toList());
        Map<Long, Product> map = productService.listByIds(ids).stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        items.forEach(i -> {
            Product p = map.get(i.getProductId());
            if (p != null) {
                i.setProductName(p.getName());
                i.setProductCover(p.getCover());
                i.setPrice(p.getPrice());
                i.setStock(p.getStock());
            }
        });
        return Result.success(items);
    }

    /**
     * 加入购物车，已存在则累加数量
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.userId();
        Long productId = Long.valueOf(String.valueOf(body.get("productId")));
        int quantity = body.get("quantity") == null ? 1 : Integer.parseInt(String.valueOf(body.get("quantity")));
        Product product = productService.getById(productId);
        if (product == null || product.getStatus() == 0) {
            throw new BizException("商品已下架");
        }
        CartItem exist = cartService.getOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId).eq(CartItem::getProductId, productId));
        if (exist == null) {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(Math.min(quantity, product.getStock()));
            item.setCreateTime(LocalDateTime.now());
            cartService.save(item);
        } else {
            int total = exist.getQuantity() + quantity;
            if (total > product.getStock()) {
                total = product.getStock();
            }
            CartItem update = new CartItem();
            update.setId(exist.getId());
            update.setQuantity(total);
            cartService.updateById(update);
        }
        return Result.success("已加入购物车", null);
    }

    /**
     * 修改数量
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        CartItem item = cartService.getById(id);
        if (item == null || !item.getUserId().equals(UserContext.userId())) {
            throw new BizException("购物车记录不存在");
        }
        Integer quantity = body.get("quantity");
        if (quantity == null || quantity < 1) {
            throw new BizException("数量不能小于1");
        }
        CartItem update = new CartItem();
        update.setId(id);
        update.setQuantity(quantity);
        cartService.updateById(update);
        return Result.success();
    }

    /**
     * 删除某一项
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        cartService.remove(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getId, id).eq(CartItem::getUserId, UserContext.userId()));
        return Result.success();
    }

    /**
     * 清空购物车
     */
    @DeleteMapping("/clear")
    public Result<Void> clear() {
        cartService.remove(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, UserContext.userId()));
        return Result.success();
    }

    /**
     * 购物车商品数量，用于导航角标
     */
    @GetMapping("/count")
    public Result<Long> count() {
        return Result.success(cartService.count(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, UserContext.userId())));
    }
}
