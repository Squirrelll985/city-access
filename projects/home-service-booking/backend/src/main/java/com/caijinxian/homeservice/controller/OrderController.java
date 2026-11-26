package com.caijinxian.homeservice.controller;

import com.caijinxian.homeservice.common.ApiResponse;
import com.caijinxian.homeservice.entity.ServiceOrder;
import com.caijinxian.homeservice.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 普通用户的订单接口：提交预约、查看记录、查看状态与取消订单。
 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 我的订单记录，status 可选（CREATED / CONFIRMED / IN_SERVICE / COMPLETED / CANCELLED）。 */
    @GetMapping
    public ApiResponse<?> mine(@RequestAttribute("userId") Long userId,
                               @RequestParam(required = false) String status) {
        List<ServiceOrder> orders = orderService.listByUser(userId, status);
        return ApiResponse.ok(orders);
    }

    @GetMapping("/{id}")
    public ApiResponse<?> detail(@PathVariable Long id,
                                 @RequestAttribute("userId") Long userId,
                                 @RequestAttribute(value = "role", required = false) String role) {
        return ApiResponse.ok(orderService.detail(id, userId, isAdmin(role)));
    }

    /** 提交订单。 */
    @PostMapping
    public ApiResponse<?> create(@RequestBody ServiceOrder order,
                                 @RequestAttribute("userId") Long userId) {
        return ApiResponse.ok(orderService.create(userId, order));
    }

    /** 取消预约。 */
    @PostMapping("/{id}/cancel")
    public ApiResponse<?> cancel(@PathVariable Long id,
                                 @RequestAttribute("userId") Long userId) {
        return ApiResponse.ok(orderService.cancel(id, userId));
    }

    /**
     * 状态变更：普通用户仅允许取消；管理员可通过 /admin/orders 或本接口推进状态。
     */
    @PutMapping("/{id}/status")
    public ApiResponse<?> updateStatus(@PathVariable Long id,
                                       @RequestParam String status,
                                       @RequestAttribute("userId") Long userId,
                                       @RequestAttribute(value = "role", required = false) String role) {
        return ApiResponse.ok(orderService.updateStatus(id, status, userId, isAdmin(role)));
    }

    private boolean isAdmin(String role) {
        return "ADMIN".equals(role);
    }
}
