package com.example.cloudmall.controller;

import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.common.Result;
import com.example.cloudmall.common.UserContext;
import com.example.cloudmall.dto.OrderCreateDTO;
import com.example.cloudmall.dto.ShipDTO;
import com.example.cloudmall.entity.Order;
import com.example.cloudmall.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /* ---------------- 消费者端 ---------------- */

    @PostMapping("/orders")
    public Result<Order> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.create(UserContext.userId(), dto));
    }

    @GetMapping("/orders/my")
    public Result<PageResult<Order>> my(@RequestParam(defaultValue = "1") int pageNum,
                                        @RequestParam(defaultValue = "5") int pageSize,
                                        @RequestParam(required = false) Integer status) {
        return Result.ok(orderService.pageMy(UserContext.userId(), pageNum, pageSize, status));
    }

    @GetMapping("/orders/{id}")
    public Result<Order> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, UserContext.userId(), false));
    }

    @PutMapping("/orders/{id}/pay")
    public Result<Void> pay(@PathVariable Long id) {
        orderService.pay(UserContext.userId(), id);
        return Result.ok();
    }

    @PutMapping("/orders/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirm(UserContext.userId(), id);
        return Result.ok();
    }

    @PutMapping("/orders/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(UserContext.userId(), id, false);
        return Result.ok();
    }

    /* ---------------- 后台管理端 ---------------- */

    @GetMapping("/admin/orders")
    public Result<PageResult<Order>> adminPage(@RequestParam(defaultValue = "1") int pageNum,
                                               @RequestParam(defaultValue = "10") int pageSize,
                                               @RequestParam(required = false) Integer status,
                                               @RequestParam(required = false) String orderNo) {
        return Result.ok(orderService.pageAdmin(pageNum, pageSize, status, orderNo));
    }

    @GetMapping("/admin/orders/{id}")
    public Result<Order> adminDetail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, UserContext.userId(), true));
    }

    @PutMapping("/admin/orders/{id}/ship")
    public Result<Void> ship(@PathVariable Long id, @Valid @RequestBody ShipDTO dto) {
        orderService.ship(id, dto.getTrackingNo());
        return Result.ok();
    }

    @PutMapping("/admin/orders/{id}/cancel")
    public Result<Void> adminCancel(@PathVariable Long id) {
        orderService.cancel(UserContext.userId(), id, true);
        return Result.ok();
    }
}
