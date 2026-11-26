package com.example.cloudmall.controller;

import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.common.Result;
import com.example.cloudmall.common.UserContext;
import com.example.cloudmall.entity.Coupon;
import com.example.cloudmall.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @GetMapping("/coupons")
    public Result<List<Coupon>> listActive() {
        return Result.ok(couponService.listActive());
    }

    @GetMapping("/coupons/my")
    public Result<List<Map<String, Object>>> my() {
        return Result.ok(couponService.my(UserContext.userId()));
    }

    @GetMapping("/coupons/available")
    public Result<List<Map<String, Object>>> available(@RequestParam BigDecimal total) {
        return Result.ok(couponService.available(UserContext.userId(), total));
    }

    @PostMapping("/coupons/{id}/receive")
    public Result<Void> receive(@PathVariable Long id) {
        couponService.receive(UserContext.userId(), id);
        return Result.ok();
    }

    @GetMapping("/admin/coupons")
    public Result<PageResult<Coupon>> adminPage(@RequestParam(defaultValue = "1") int pageNum,
                                                @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(couponService.adminPage(pageNum, pageSize));
    }

    @PostMapping("/admin/coupons")
    public Result<Void> save(@RequestBody Coupon coupon) {
        couponService.save(coupon);
        return Result.ok();
    }

    @PutMapping("/admin/coupons/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Coupon coupon) {
        coupon.setId(id);
        couponService.update(coupon);
        return Result.ok();
    }

    @DeleteMapping("/admin/coupons/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        couponService.delete(id);
        return Result.ok();
    }
}
