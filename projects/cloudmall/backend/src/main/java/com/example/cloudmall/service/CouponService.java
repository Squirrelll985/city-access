package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.entity.Coupon;
import com.example.cloudmall.entity.UserCoupon;
import com.example.cloudmall.mapper.CouponMapper;
import com.example.cloudmall.mapper.UserCouponMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;

    public List<Coupon> listActive() {
        return couponMapper.selectList(Wrappers.<Coupon>lambdaQuery()
                .eq(Coupon::getStatus, 1)
                .gt(Coupon::getEndTime, LocalDateTime.now())
                .orderByAsc(Coupon::getThresholdAmount));
    }

    public PageResult<Coupon> adminPage(int pageNum, int pageSize) {
        return PageResult.of(couponMapper.selectPage(new Page<>(Math.max(pageNum, 1), pageSize),
                Wrappers.<Coupon>lambdaQuery().orderByDesc(Coupon::getId)));
    }

    public void save(Coupon coupon) {
        check(coupon);
        if (coupon.getStatus() == null) {
            coupon.setStatus(1);
        }
        if (coupon.getReceived() == null) {
            coupon.setReceived(0);
        }
        couponMapper.insert(coupon);
    }

    public void update(Coupon coupon) {
        if (coupon.getId() == null || couponMapper.selectById(coupon.getId()) == null) {
            throw new BizException("优惠券不存在");
        }
        check(coupon);
        couponMapper.updateById(coupon);
    }

    public void delete(Long id) {
        couponMapper.deleteById(id);
    }

    public void receive(Long userId, Long couponId) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || coupon.getStatus() == null || coupon.getStatus() != 1) {
            throw new BizException("优惠券不存在或已停用");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            throw new BizException("优惠券不在领取时间内");
        }
        if (coupon.getReceived() != null && coupon.getTotal() != null && coupon.getReceived() >= coupon.getTotal()) {
            throw new BizException("优惠券已被领完");
        }
        Long count = userCouponMapper.selectCount(Wrappers.<UserCoupon>lambdaQuery()
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getCouponId, couponId));
        if (count != null && count > 0) {
            throw new BizException("您已经领取过该优惠券");
        }
        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setCouponId(couponId);
        userCoupon.setUserId(userId);
        userCoupon.setStatus(0);
        userCoupon.setReceiveTime(now);
        userCouponMapper.insert(userCoupon);
        coupon.setReceived((coupon.getReceived() == null ? 0 : coupon.getReceived()) + 1);
        couponMapper.updateById(coupon);
    }

    public List<Map<String, Object>> my(Long userId) {
        List<UserCoupon> list = userCouponMapper.selectList(Wrappers.<UserCoupon>lambdaQuery()
                .eq(UserCoupon::getUserId, userId)
                .orderByDesc(UserCoupon::getId));
        if (list.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, Coupon> coupons = couponMapper.selectBatchIds(
                        list.stream().map(UserCoupon::getCouponId).collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(Coupon::getId, c -> c));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (UserCoupon uc : list) {
            Coupon c = coupons.get(uc.getCouponId());
            if (c == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userCouponId", uc.getId());
            row.put("couponId", c.getId());
            row.put("name", c.getName());
            row.put("thresholdAmount", c.getThresholdAmount());
            row.put("discountAmount", c.getDiscountAmount());
            row.put("status", uc.getStatus());
            row.put("endTime", c.getEndTime());
            rows.add(row);
        }
        return rows;
    }

    /** 订单可用优惠券：未使用、在有效期内、满足门槛 */
    public List<Map<String, Object>> available(Long userId, BigDecimal total) {
        List<Map<String, Object>> all = my(userId);
        LocalDateTime now = LocalDateTime.now();
        return all.stream()
                .filter(r -> Integer.valueOf(0).equals(r.get("status")))
                .filter(r -> ((BigDecimal) r.get("thresholdAmount")).compareTo(total) <= 0)
                .filter(r -> ((LocalDateTime) r.get("endTime")).isAfter(now))
                .collect(Collectors.toList());
    }

    private void check(Coupon coupon) {
        if (coupon.getStartTime() == null || coupon.getEndTime() == null) {
            throw new BizException("请选择优惠券有效期");
        }
        if (!coupon.getEndTime().isAfter(coupon.getStartTime())) {
            throw new BizException("结束时间必须晚于开始时间");
        }
        if (coupon.getDiscountAmount() == null || coupon.getDiscountAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("优惠金额必须大于 0");
        }
        if (coupon.getThresholdAmount() == null || coupon.getThresholdAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("使用门槛不能小于 0");
        }
    }
}
