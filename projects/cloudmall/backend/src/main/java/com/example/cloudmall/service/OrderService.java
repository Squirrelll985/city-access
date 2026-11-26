package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.dto.OrderCreateDTO;
import com.example.cloudmall.entity.Address;
import com.example.cloudmall.entity.CartItem;
import com.example.cloudmall.entity.Coupon;
import com.example.cloudmall.entity.Order;
import com.example.cloudmall.entity.OrderItem;
import com.example.cloudmall.entity.Product;
import com.example.cloudmall.entity.User;
import com.example.cloudmall.entity.UserCoupon;
import com.example.cloudmall.mapper.AddressMapper;
import com.example.cloudmall.mapper.CartItemMapper;
import com.example.cloudmall.mapper.CouponMapper;
import com.example.cloudmall.mapper.OrderItemMapper;
import com.example.cloudmall.mapper.OrderMapper;
import com.example.cloudmall.mapper.ProductMapper;
import com.example.cloudmall.mapper.UserCouponMapper;
import com.example.cloudmall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final CartItemMapper cartItemMapper;
    private final AddressMapper addressMapper;
    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final UserMapper userMapper;

    /**
     * 创建订单：校验库存 -> 计算金额/优惠 -> 扣减库存 -> 写订单与明细 -> 清理购物车
     */
    @Transactional(rollbackFor = Exception.class)
    public Order create(Long userId, OrderCreateDTO dto) {
        Address address = addressMapper.selectById(dto.getAddressId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BizException("收货地址不存在");
        }

        List<CartItem> cartItems;
        if (dto.getCartItemIds() != null && !dto.getCartItemIds().isEmpty()) {
            cartItems = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                    .eq(CartItem::getUserId, userId)
                    .in(CartItem::getId, dto.getCartItemIds()));
        } else {
            cartItems = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                    .eq(CartItem::getUserId, userId)
                    .eq(CartItem::getChecked, 1));
        }
        if (cartItems.isEmpty()) {
            throw new BizException("请先选择要结算的商品");
        }

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem ci : cartItems) {
            Product product = productMapper.selectById(ci.getProductId());
            if (product == null) {
                throw new BizException("商品不存在或已删除");
            }
            if (product.getStatus() == null || product.getStatus() != 1) {
                throw new BizException("商品已下架：" + product.getName());
            }
            if (ci.getQuantity() == null || ci.getQuantity() <= 0) {
                throw new BizException("商品数量不正确");
            }
            if (product.getStock() < ci.getQuantity()) {
                throw new BizException("库存不足：" + product.getName());
            }
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));

            OrderItem item = new OrderItem();
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setProductImage(product.getMainImage());
            item.setPrice(product.getPrice());
            item.setQuantity(ci.getQuantity());
            orderItems.add(item);
        }

        BigDecimal discount = BigDecimal.ZERO;
        UserCoupon userCoupon = null;
        if (dto.getUserCouponId() != null) {
            userCoupon = userCouponMapper.selectById(dto.getUserCouponId());
            if (userCoupon == null || !userCoupon.getUserId().equals(userId) || userCoupon.getStatus() != 0) {
                throw new BizException("优惠券不可用");
            }
            Coupon coupon = couponMapper.selectById(userCoupon.getCouponId());
            LocalDateTime now = LocalDateTime.now();
            if (coupon == null || coupon.getStatus() != 1
                    || now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
                throw new BizException("优惠券已失效");
            }
            if (total.compareTo(coupon.getThresholdAmount()) < 0) {
                throw new BizException("订单金额未达到优惠券使用门槛");
            }
            discount = coupon.getDiscountAmount().min(total);
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(total);
        order.setDiscountAmount(discount);
        order.setPayAmount(total.subtract(discount));
        order.setStatus(0);
        order.setReceiver(address.getReceiver());
        order.setPhone(address.getPhone());
        order.setAddress(joinAddress(address));
        order.setRemark(dto.getRemark());
        order.setUserCouponId(dto.getUserCouponId());
        order.setCreateTime(LocalDateTime.now());
        orderMapper.insert(order);

        for (OrderItem item : orderItems) {
            // 带库存条件的更新，避免并发超卖
            if (productMapper.deductStock(item.getProductId(), item.getQuantity()) == 0) {
                throw new BizException("库存不足：" + item.getProductName());
            }
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }

        List<Long> cartIds = cartItems.stream().map(CartItem::getId).collect(Collectors.toList());
        cartItemMapper.deleteBatchIds(cartIds);

        if (userCoupon != null) {
            userCoupon.setStatus(1);
            userCoupon.setOrderId(order.getId());
            userCoupon.setUseTime(LocalDateTime.now());
            userCouponMapper.updateById(userCoupon);
        }

        order.setItems(orderItems);
        return order;
    }

    /** 模拟支付 */
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long userId, Long orderId) {
        Order order = getOrder(orderId);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该订单");
        }
        if (order.getStatus() != 0) {
            throw new BizException("当前订单状态不可支付");
        }
        order.setStatus(1);
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);
        itemsOf(orderId).forEach(i -> productMapper.increaseSales(i.getProductId(), i.getQuantity()));
    }

    /** 商家发货 */
    public void ship(Long orderId, String trackingNo) {
        Order order = getOrder(orderId);
        if (order.getStatus() != 1) {
            throw new BizException("只有待发货订单可以发货");
        }
        order.setStatus(2);
        order.setTrackingNo(trackingNo);
        order.setShipTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    /** 确认收货 */
    public void confirm(Long userId, Long orderId) {
        Order order = getOrder(orderId);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该订单");
        }
        if (order.getStatus() != 2) {
            throw new BizException("只有已发货订单可以确认收货");
        }
        order.setStatus(3);
        order.setFinishTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    /** 取消订单：回滚库存、销量与优惠券 */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, Long orderId, boolean admin) {
        Order order = getOrder(orderId);
        if (!admin && !order.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该订单");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new BizException("当前订单状态不可取消");
        }
        boolean paid = order.getStatus() == 1;
        for (OrderItem item : itemsOf(orderId)) {
            productMapper.restoreStock(item.getProductId(), item.getQuantity());
            if (paid) {
                productMapper.decreaseSales(item.getProductId(), item.getQuantity());
            }
        }
        if (order.getUserCouponId() != null) {
            userCouponMapper.update(null, Wrappers.<UserCoupon>lambdaUpdate()
                    .eq(UserCoupon::getId, order.getUserCouponId())
                    .set(UserCoupon::getStatus, 0)
                    .set(UserCoupon::getOrderId, null)
                    .set(UserCoupon::getUseTime, null));
        }
        order.setStatus(4);
        order.setCancelTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    public PageResult<Order> pageAdmin(int pageNum, int pageSize, Integer status, String orderNo) {
        var wrapper = Wrappers.<Order>lambdaQuery();
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        if (StringUtils.hasText(orderNo)) {
            wrapper.and(q -> q.like(Order::getOrderNo, orderNo).or().like(Order::getReceiver, orderNo));
        }
        wrapper.orderByDesc(Order::getId);
        Page<Order> page = orderMapper.selectPage(new Page<>(Math.max(pageNum, 1), pageSize), wrapper);
        enrich(page.getRecords());
        return PageResult.of(page);
    }

    public PageResult<Order> pageMy(Long userId, int pageNum, int pageSize, Integer status) {
        var wrapper = Wrappers.<Order>lambdaQuery().eq(Order::getUserId, userId);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.orderByDesc(Order::getId);
        Page<Order> page = orderMapper.selectPage(new Page<>(Math.max(pageNum, 1), pageSize), wrapper);
        enrich(page.getRecords());
        return PageResult.of(page);
    }

    public Order detail(Long orderId, Long userId, boolean admin) {
        Order order = getOrder(orderId);
        if (!admin && !order.getUserId().equals(userId)) {
            throw new BizException(403, "无权查看该订单");
        }
        order.setItems(itemsOf(orderId));
        User user = userMapper.selectById(order.getUserId());
        if (user != null) {
            order.setUsername(StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername());
        }
        return order;
    }

    public long countByStatus(int status) {
        return orderMapper.countByStatus(status);
    }

    private Order getOrder(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("订单不存在");
        }
        return order;
    }

    private List<OrderItem> itemsOf(Long orderId) {
        return orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, orderId));
    }

    private void enrich(List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            return;
        }
        List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        Map<Long, List<OrderItem>> itemMap = orderItemMapper.selectList(
                        Wrappers.<OrderItem>lambdaQuery().in(OrderItem::getOrderId, orderIds))
                .stream().collect(Collectors.groupingBy(OrderItem::getOrderId));
        Set<Long> userIds = orders.stream().map(Order::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        for (Order order : orders) {
            order.setItems(itemMap.getOrDefault(order.getId(), Collections.emptyList()));
            User user = userMap.get(order.getUserId());
            if (user != null) {
                order.setUsername(StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername());
            }
        }
    }

    private String joinAddress(Address address) {
        String region = address.getRegion() == null ? "" : address.getRegion();
        String detail = address.getDetail() == null ? "" : address.getDetail();
        return (region + " " + detail).trim();
    }

    private String generateOrderNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "CM" + time + ThreadLocalRandom.current().nextInt(1000, 9999);
    }
}
