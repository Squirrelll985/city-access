package com.caijinxian.homeservice.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.caijinxian.homeservice.common.ApiResponse;
import com.caijinxian.homeservice.entity.Review;
import com.caijinxian.homeservice.entity.ServiceOrder;
import com.caijinxian.homeservice.mapper.ReviewMapper;
import com.caijinxian.homeservice.mapper.ServiceOrderMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 服务评价：只有完成且属于当前用户的订单可以提交一次结构化评价。
 */
@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewMapper reviewMapper;
    private final ServiceOrderMapper orderMapper;

    public ReviewController(ReviewMapper reviewMapper, ServiceOrderMapper orderMapper) {
        this.reviewMapper = reviewMapper;
        this.orderMapper = orderMapper;
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody Review review,
                                 @RequestAttribute("userId") Long userId) {
        if (review.getOrderId() == null) {
            return ApiResponse.fail("订单不能为空");
        }
        ServiceOrder order = orderMapper.selectById(review.getOrderId());
        if (order == null) {
            return ApiResponse.fail("订单不存在");
        }
        if (!Objects.equals(order.getUserId(), userId)) {
            return ApiResponse.fail("无权评价该订单");
        }
        if (!"COMPLETED".equals(order.getStatus())) {
            return ApiResponse.fail("订单完成后才能评价");
        }
        Long count = reviewMapper.selectCount(
                new QueryWrapper<Review>().eq("order_id", review.getOrderId()));
        if (count != null && count > 0) {
            return ApiResponse.fail("该订单已经评价过");
        }
        if (!validScore(review.getSkillScore()) || !validScore(review.getAttitudeScore())
                || !validScore(review.getPunctualityScore())) {
            return ApiResponse.fail("评分必须在 1 到 5 之间");
        }
        if (review.getContent() != null && review.getContent().length() > 500) {
            return ApiResponse.fail("评价内容不能超过 500 个字符");
        }
        review.setId(null);
        review.setUserId(userId);
        review.setProviderId(order.getProviderId());
        review.setCreatedAt(LocalDateTime.now());
        reviewMapper.insert(review);
        return ApiResponse.ok(review);
    }

    /** 查询某笔订单的评价，订单详情页展示用。 */
    @GetMapping("/order/{orderId}")
    public ApiResponse<?> byOrder(@PathVariable Long orderId,
                                  @RequestAttribute("userId") Long userId,
                                  @RequestAttribute(value = "role", required = false) String role) {
        ServiceOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            return ApiResponse.fail("订单不存在");
        }
        if (!"ADMIN".equals(role) && !Objects.equals(order.getUserId(), userId)) {
            return ApiResponse.fail("无权查看该评价");
        }
        Review review = reviewMapper.selectOne(new QueryWrapper<Review>().eq("order_id", orderId));
        return ApiResponse.ok(review);
    }

    private boolean validScore(Integer score) {
        return score != null && score >= 1 && score <= 5;
    }
}
