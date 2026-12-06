package com.campus.canteen.service;

import com.campus.canteen.common.ApiException;
import com.campus.canteen.domain.CanteenOrder;
import com.campus.canteen.domain.Dish;
import com.campus.canteen.domain.OrderItem;
import com.campus.canteen.dto.OrderCreateRequest;
import com.campus.canteen.mapper.DishMapper;
import com.campus.canteen.mapper.OrderItemMapper;
import com.campus.canteen.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final DishMapper dishMapper;

    @Transactional
    public CanteenOrder create(Long userId, OrderCreateRequest req) {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderCreateRequest.Line line : req.getItems()) {
            Dish dish = dishMapper.findById(line.getDishId());
            if (dish == null) {
                throw new ApiException(400, "菜品不存在");
            }
            if (!"ON_SALE".equals(dish.getStatus())) {
                throw new ApiException(400, "菜品已下架: " + dish.getName());
            }
            if (dish.getStock() < line.getQuantity()) {
                throw new ApiException(409, "库存不足: " + dish.getName());
            }
            BigDecimal lineTotal = dish.getPrice().multiply(BigDecimal.valueOf(line.getQuantity()));
            total = total.add(lineTotal);
        }
        total = total.setScale(2, RoundingMode.HALF_UP);

        CanteenOrder order = new CanteenOrder();
        order.setUserId(userId);
        order.setOrderNo(newOrderNo());
        order.setTotalAmount(total);
        order.setStatus("PENDING_PAYMENT");
        order.setRemark(trimRemark(req.getRemark()));
        orderMapper.insertOrder(order);

        for (OrderCreateRequest.Line line : req.getItems()) {
            Dish dish = dishMapper.findById(line.getDishId());
            OrderItem oi = new OrderItem();
            oi.setOrderId(order.getId());
            oi.setDishId(dish.getId());
            oi.setDishName(dish.getName());
            oi.setUnitPrice(dish.getPrice());
            oi.setQuantity(line.getQuantity());
            orderItemMapper.insert(oi);
        }

        return loadDetail(order.getId());
    }

    @Transactional
    public CanteenOrder pay(Long userId, Long orderId) {
        CanteenOrder order = orderMapper.findById(orderId);
        if (order == null) {
            throw new ApiException(404, "订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new ApiException(403, "无权支付该订单");
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new ApiException(400, "当前状态不可支付（模拟支付仅支持待支付）");
        }

        List<OrderItem> items = orderItemMapper.findByOrderId(orderId);
        for (OrderItem item : items) {
            int n = dishMapper.decreaseStock(item.getDishId(), item.getQuantity());
            if (n == 0) {
                throw new ApiException(409, "扣减库存失败，请稍后重试: " + item.getDishName());
            }
        }

        String pickup = generatePickupCode();
        int updated = orderMapper.updatePaid(orderId, pickup);
        if (updated == 0) {
            throw new ApiException(409, "更新订单失败");
        }
        return loadDetail(orderId);
    }

    public CanteenOrder loadDetail(Long orderId) {
        CanteenOrder order = orderMapper.findById(orderId);
        if (order == null) {
            return null;
        }
        order.setItems(orderItemMapper.findByOrderId(orderId));
        return order;
    }

    public List<CanteenOrder> listMine(Long userId) {
        return orderMapper.listByUser(userId);
    }

    public CanteenOrder getForUser(Long userId, Long orderId) {
        CanteenOrder order = loadDetail(orderId);
        if (order == null) {
            throw new ApiException(404, "订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new ApiException(403, "无权查看");
        }
        return order;
    }

    @Transactional
    public CanteenOrder completeByPickupCode(String code) {
        String normalized = code == null ? "" : code.trim();
        if (normalized.isEmpty()) {
            throw new ApiException(400, "取餐码无效");
        }
        CanteenOrder order = orderMapper.findPaidByPickupCode(normalized);
        if (order == null) {
            throw new ApiException(404, "未找到待核销订单");
        }
        int n = orderMapper.markCompleted(order.getId());
        if (n == 0) {
            throw new ApiException(409, "核销失败");
        }
        return loadDetail(order.getId());
    }

    private static String trimRemark(String remark) {
        if (remark == null) {
            return null;
        }
        String t = remark.trim();
        return t.isEmpty() ? null : t.substring(0, Math.min(200, t.length()));
    }

    private static String newOrderNo() {
        return "O" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    private String generatePickupCode() {
        for (int i = 0; i < 40; i++) {
            String code = String.format("%06d", ThreadLocalRandom.current().nextInt(0, 1_000_000));
            if (orderMapper.countActivePickupCode(code) == 0) {
                return code;
            }
        }
        throw new ApiException(500, "生成取餐码失败");
    }
}
