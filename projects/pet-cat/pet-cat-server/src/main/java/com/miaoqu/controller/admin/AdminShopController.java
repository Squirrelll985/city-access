package com.miaoqu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.OrderItem;
import com.miaoqu.entity.Orders;
import com.miaoqu.entity.Product;
import com.miaoqu.entity.ProductCategory;
import com.miaoqu.entity.SysUser;
import com.miaoqu.service.OrderItemService;
import com.miaoqu.service.OrdersService;
import com.miaoqu.service.ProductCategoryService;
import com.miaoqu.service.ProductService;
import com.miaoqu.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台商城管理接口：分类、商品、订单
 */
@RestController
@RequestMapping("/api/admin")
public class AdminShopController {

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductCategoryService categoryService;

    @Autowired
    private OrdersService ordersService;

    @Autowired
    private OrderItemService orderItemService;

    @Autowired
    private SysUserService userService;

    // ==================== 分类 ====================

    @GetMapping("/category/list")
    public Result<List<ProductCategory>> categoryList() {
        return Result.success(categoryService.list(Wrappers.<ProductCategory>lambdaQuery()
                .orderByAsc(ProductCategory::getSort)));
    }

    @PostMapping("/category/save")
    public Result<Void> saveCategory(@RequestBody ProductCategory category) {
        if (!StringUtils.hasText(category.getName())) {
            throw new BizException("请填写分类名称");
        }
        if (category.getId() == null) {
            categoryService.save(category);
        } else {
            categoryService.updateById(category);
        }
        return Result.success("保存成功", null);
    }

    @DeleteMapping("/category/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        long used = productService.count(Wrappers.<Product>lambdaQuery().eq(Product::getCategoryId, id));
        if (used > 0) {
            throw new BizException("该分类下还有商品，不能删除");
        }
        categoryService.removeById(id);
        return Result.success("已删除", null);
    }

    // ==================== 商品 ====================

    @GetMapping("/product/list")
    public Result<PageResult<Product>> productList(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "8") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Long categoryId,
                                                   @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Product> qw = Wrappers.<Product>lambdaQuery()
                .orderByDesc(Product::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            qw.like(Product::getName, keyword);
        }
        if (categoryId != null) {
            qw.eq(Product::getCategoryId, categoryId);
        }
        if (status != null) {
            qw.eq(Product::getStatus, status);
        }
        Page<Product> p = productService.page(new Page<>(page, size), qw);
        List<Product> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(Product::getCategoryId)
                    .filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
            if (!ids.isEmpty()) {
                Map<Long, String> map = categoryService.listByIds(ids).stream()
                        .collect(Collectors.toMap(ProductCategory::getId, ProductCategory::getName, (a, b) -> a));
                records.forEach(r -> r.setCategoryName(map.get(r.getCategoryId())));
            }
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    @PostMapping("/product/save")
    public Result<Void> saveProduct(@RequestBody Product product) {
        if (!StringUtils.hasText(product.getName())) {
            throw new BizException("请填写商品名称");
        }
        if (product.getPrice() == null) {
            throw new BizException("请填写商品价格");
        }
        if (product.getId() == null) {
            if (product.getSales() == null) {
                product.setSales(0);
            }
            if (product.getStatus() == null) {
                product.setStatus(1);
            }
            product.setCreateTime(LocalDateTime.now());
            productService.save(product);
        } else {
            productService.updateById(product);
        }
        return Result.success("保存成功", null);
    }

    @DeleteMapping("/product/{id}")
    public Result<Void> deleteProduct(@PathVariable Long id) {
        productService.removeById(id);
        return Result.success("已删除", null);
    }

    @PutMapping("/product/{id}/status")
    public Result<Void> productStatus(@PathVariable Long id, @RequestParam Integer status) {
        Product p = new Product();
        p.setId(id);
        p.setStatus(status);
        productService.updateById(p);
        return Result.success();
    }

    // ==================== 订单 ====================

    @GetMapping("/order/list")
    public Result<PageResult<Orders>> orderList(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "8") long size,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<Orders> qw = Wrappers.<Orders>lambdaQuery()
                .orderByDesc(Orders::getCreateTime);
        if (status != null) {
            qw.eq(Orders::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(Orders::getOrderNo, keyword)
                    .or().like(Orders::getReceiver, keyword)
                    .or().like(Orders::getPhone, keyword));
        }
        Page<Orders> p = ordersService.page(new Page<>(page, size), qw);
        List<Orders> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(Orders::getId).collect(Collectors.toList());
            Map<Long, List<OrderItem>> map = orderItemService.list(Wrappers.<OrderItem>lambdaQuery()
                            .in(OrderItem::getOrderId, ids)).stream()
                    .collect(Collectors.groupingBy(OrderItem::getOrderId));
            List<Long> userIds = records.stream().map(Orders::getUserId).distinct().collect(Collectors.toList());
            Map<Long, SysUser> userMap = userService.listByIds(userIds).stream()
                    .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
            records.forEach(o -> {
                o.setItemList(map.getOrDefault(o.getId(), new ArrayList<>()));
                SysUser u = userMap.get(o.getUserId());
                if (u != null) {
                    o.setNickname(u.getNickname());
                }
            });
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    @GetMapping("/order/detail/{id}")
    public Result<Orders> orderDetail(@PathVariable Long id) {
        Orders order = ordersService.getById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        order.setItemList(orderItemService.list(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, id)));
        SysUser user = userService.getById(order.getUserId());
        if (user != null) {
            order.setNickname(user.getNickname());
        }
        return Result.success(order);
    }

    /**
     * 发货
     */
    @PutMapping("/order/{id}/ship")
    public Result<Void> ship(@PathVariable Long id) {
        Orders order = ordersService.getById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != 1) {
            throw new BizException("只有已付款的订单才能发货");
        }
        Orders update = new Orders();
        update.setId(id);
        update.setStatus(2);
        update.setShipTime(LocalDateTime.now());
        ordersService.updateById(update);
        return Result.success("已发货", null);
    }
}
