package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.cloudmall.entity.Order;
import com.example.cloudmall.entity.Product;
import com.example.cloudmall.entity.User;
import com.example.cloudmall.mapper.OrderMapper;
import com.example.cloudmall.mapper.ProductMapper;
import com.example.cloudmall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;

    public Map<String, Object> dashboard() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("todaySales", orderMapper.sumPaidSince(todayStart));
        data.put("todayOrders", orderMapper.countCreatedSince(todayStart));
        data.put("todayUsers", userMapper.countCreatedSince(todayStart));
        data.put("totalUsers", userMapper.selectCount(null));
        data.put("totalProducts", productMapper.selectCount(null));
        data.put("pendingShip", orderMapper.countByStatus(1));
        data.put("lowStock", productMapper.selectCount(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStatus, 1)
                .le(Product::getStock, 10)));
        data.put("totalSales", orderMapper.sumPaidSince(LocalDateTime.of(2000, 1, 1, 0, 0)));
        data.put("trend", trend());
        data.put("hotProducts", productMapper.selectList(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales)
                .last("limit 5")));
        data.put("recentOrders", recentOrders());
        return data;
    }

    /** 近 7 日销售额/订单量趋势（补齐没有数据的日期） */
    private List<Map<String, Object>> trend() {
        LocalDate start = LocalDate.now().minusDays(6);
        List<Map<String, Object>> raw = orderMapper.dailyTrend(start.atStartOfDay());
        Map<String, Map<String, Object>> rawMap = raw.stream()
                .collect(Collectors.toMap(r -> String.valueOf(r.get("day")), r -> r, (a, b) -> a));
        List<Map<String, Object>> points = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            Map<String, Object> row = rawMap.get(day.format(DateTimeFormatter.ISO_LOCAL_DATE));
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", day.format(DateTimeFormatter.ofPattern("MM-dd")));
            point.put("amount", row == null ? BigDecimal.ZERO : row.get("amount"));
            point.put("orders", row == null ? 0 : row.get("orders"));
            points.add(point);
        }
        return points;
    }

    private List<Order> recentOrders() {
        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .orderByDesc(Order::getId)
                .last("limit 6"));
        if (orders.isEmpty()) {
            return orders;
        }
        Map<Long, User> users = userMapper.selectBatchIds(
                        orders.stream().map(Order::getUserId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::getId, u -> u));
        orders.forEach(o -> {
            User u = users.get(o.getUserId());
            if (u != null) {
                o.setUsername(StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername());
            }
        });
        return orders;
    }
}
