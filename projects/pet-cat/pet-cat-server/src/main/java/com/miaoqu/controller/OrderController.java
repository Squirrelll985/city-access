package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CartItem;
import com.miaoqu.entity.OrderItem;
import com.miaoqu.entity.Orders;
import com.miaoqu.entity.Product;
import com.miaoqu.entity.UserAddress;
import com.miaoqu.service.CartItemService;
import com.miaoqu.service.OrderItemService;
import com.miaoqu.service.OrdersService;
import com.miaoqu.service.ProductService;
import com.miaoqu.service.UserAddressService;
import com.miaoqu.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * 商城订单接口
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    /** 满99元包邮 */
    private static final BigDecimal FREE_FREIGHT = new BigDecimal("99");
    private static final BigDecimal FREIGHT = new BigDecimal("10");

    @Autowired
    private OrdersService ordersService;

    @Autowired
    private OrderItemService orderItemService;

    @Autowired
    private ProductService productService;

    @Autowired
    private UserAddressService addressService;

    @Autowired
    private CartItemService cartService;

    /**
     * 提交订单
     */
    @PostMapping("/create")
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.userId();
        Object addressIdObj = body.get("addressId");
        if (addressIdObj == null) {
            throw new BizException("请选择收货地址");
        }
        UserAddress address = addressService.getById(Long.valueOf(addressIdObj.toString()));
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BizException("收货地址不存在");
        }
        Object itemsObj = body.get("items");
        if (!(itemsObj instanceof List) || ((List<?>) itemsObj).isEmpty()) {
            throw new BizException("订单中没有商品");
        }
        List<?> rawItems = (List<?>) itemsObj;
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Object o : rawItems) {
            Map<?, ?> m = (Map<?, ?>) o;
            Long productId = Long.valueOf(String.valueOf(m.get("productId")));
            int quantity = Integer.parseInt(String.valueOf(m.get("quantity")));
            if (quantity < 1) {
                throw new BizException("商品数量不能小于1");
            }
            Product product = productService.getById(productId);
            if (product == null || product.getStatus() == 0) {
                throw new BizException("商品已下架，请重新选择");
            }
            if (product.getStock() < quantity) {
                throw new BizException("商品【" + product.getName() + "】库存不足");
            }
            OrderItem item = new OrderItem();
            item.setProductId(productId);
            item.setProductName(product.getName());
            item.setProductCover(product.getCover());
            item.setPrice(product.getPrice());
            item.setQuantity(quantity);
            orderItems.add(item);
            total = total.add(product.getPrice().multiply(new BigDecimal(quantity)));
        }
        BigDecimal freight = total.compareTo(FREE_FREIGHT) >= 0 ? BigDecimal.ZERO : FREIGHT;
        Orders order = new Orders();
        order.setOrderNo(generateNo("MQ"));
        order.setUserId(userId);
        order.setTotalAmount(total);
        order.setFreight(freight);
        order.setPayAmount(total.add(freight));
        order.setReceiver(address.getReceiver());
        order.setPhone(address.getPhone());
        order.setAddress((address.getProvince() == null ? "" : address.getProvince())
                + (address.getCity() == null ? "" : address.getCity())
                + (address.getDistrict() == null ? "" : address.getDistrict())
                + (address.getDetail() == null ? "" : address.getDetail()));
        order.setStatus(0);
        order.setRemark(body.get("remark") == null ? null : body.get("remark").toString());
        order.setCreateTime(LocalDateTime.now());
        ordersService.save(order);

        for (OrderItem item : orderItems) {
            item.setOrderId(order.getId());
            orderItemService.save(item);
            // 扣减库存并累加销量
            Product p = productService.getById(item.getProductId());
            Product update = new Product();
            update.setId(p.getId());
            update.setStock(p.getStock() - item.getQuantity());
            update.setSales((p.getSales() == null ? 0 : p.getSales()) + item.getQuantity());
            productService.updateById(update);
        }
        // 清理购物车中已下单的商品
        Object cartIds = body.get("cartIds");
        if (cartIds instanceof List && !((List<?>) cartIds).isEmpty()) {
            List<Long> ids = ((List<?>) cartIds).stream()
                    .map(x -> Long.valueOf(String.valueOf(x))).collect(Collectors.toList());
            cartService.remove(Wrappers.<CartItem>lambdaQuery()
                    .eq(CartItem::getUserId, userId).in(CartItem::getId, ids));
        }
        Map<String, Object> data = new HashMap<>(4);
        data.put("id", order.getId());
        data.put("orderNo", order.getOrderNo());
        data.put("payAmount", order.getPayAmount());
        return Result.success("下单成功", data);
    }

    /**
     * 我的订单
     */
    @GetMapping("/list")
    public Result<PageResult<Orders>> list(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "5") long size,
                                           @RequestParam(required = false) Integer status) {
        Page<Orders> p = ordersService.page(new Page<>(page, size),
                Wrappers.<Orders>lambdaQuery()
                        .eq(Orders::getUserId, UserContext.userId())
                        .eq(status != null, Orders::getStatus, status)
                        .orderByDesc(Orders::getCreateTime));
        fillItems(p.getRecords());
        return Result.success(PageResult.of(p.getTotal(), p.getRecords(), page, size));
    }

    /**
     * 订单详情
     */
    @GetMapping("/detail/{id}")
    public Result<Orders> detail(@PathVariable Long id) {
        Orders order = ordersService.getById(id);
        if (order == null || !order.getUserId().equals(UserContext.userId())) {
            throw new BizException("订单不存在");
        }
        fillItems(java.util.Collections.singletonList(order));
        return Result.success(order);
    }

    /**
     * 模拟支付
     */
    @PutMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable Long id) {
        Orders order = ordersService.getById(id);
        if (order == null || !order.getUserId().equals(UserContext.userId())) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BizException("订单状态不正确");
        }
        Orders update = new Orders();
        update.setId(id);
        update.setStatus(1);
        update.setPayTime(LocalDateTime.now());
        ordersService.updateById(update);
        return Result.success("支付成功", null);
    }

    /**
     * 取消订单，库存回滚
     */
    @PutMapping("/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(@PathVariable Long id) {
        Orders order = ordersService.getById(id);
        if (order == null || !order.getUserId().equals(UserContext.userId())) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new BizException("当前订单不能取消");
        }
        Orders update = new Orders();
        update.setId(id);
        update.setStatus(4);
        ordersService.updateById(update);
        List<OrderItem> items = orderItemService.list(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, id));
        for (OrderItem item : items) {
            Product p = productService.getById(item.getProductId());
            if (p != null) {
                Product pu = new Product();
                pu.setId(p.getId());
                pu.setStock(p.getStock() + item.getQuantity());
                pu.setSales(Math.max(0, (p.getSales() == null ? 0 : p.getSales()) - item.getQuantity()));
                productService.updateById(pu);
            }
        }
        return Result.success("订单已取消", null);
    }

    /**
     * 确认收货
     */
    @PutMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        Orders order = ordersService.getById(id);
        if (order == null || !order.getUserId().equals(UserContext.userId())) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() != 2) {
            throw new BizException("订单还未发货");
        }
        Orders update = new Orders();
        update.setId(id);
        update.setStatus(3);
        update.setFinishTime(LocalDateTime.now());
        ordersService.updateById(update);
        return Result.success("感谢你的确认，祝猫咪吃得开心", null);
    }

    private void fillItems(List<Orders> orders) {
        if (orders == null || orders.isEmpty()) {
            return;
        }
        List<Long> ids = orders.stream().map(Orders::getId).collect(Collectors.toList());
        List<OrderItem> items = orderItemService.list(Wrappers.<OrderItem>lambdaQuery()
                .in(OrderItem::getOrderId, ids));
        Map<Long, List<OrderItem>> map = items.stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
        orders.forEach(o -> o.setItemList(map.getOrDefault(o.getId(), new ArrayList<>())));
    }

    /**
     * 生成业务单号：前缀 + 时间 + 随机数
     */
    static String generateNo(String prefix) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = new Random().nextInt(900) + 100;
        return prefix + time + random;
    }
}
