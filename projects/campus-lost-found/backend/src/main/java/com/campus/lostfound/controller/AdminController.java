package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.common.UserContext;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.service.ClaimRecordService;
import com.campus.lostfound.service.FoundItemService;
import com.campus.lostfound.service.LostItemService;
import com.campus.lostfound.service.UserService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台管理：用户管理、信息审核、数据统计
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Resource
    private UserService userService;

    @Resource
    private LostItemService lostItemService;

    @Resource
    private FoundItemService foundItemService;

    @Resource
    private ClaimRecordService claimRecordService;

    /**
     * 用户列表
     */
    @GetMapping("/users")
    public Result users(@RequestParam(defaultValue = "1") Integer page,
                        @RequestParam(defaultValue = "10") Integer size,
                        String keyword) {
        requireAdmin();
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getRealName, keyword)
                    .or().like(User::getPhone, keyword));
        }
        wrapper.orderByAsc(User::getUserId);
        IPage<User> result = userService.page(new Page<>(page, size), wrapper);
        return Result.ok(result);
    }

    /**
     * 禁用 / 恢复用户
     */
    @PutMapping("/user/{id}")
    public Result disable(@PathVariable Long id, @RequestParam Boolean disabled) {
        requireAdmin();
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            return Result.error("不能禁用管理员账号");
        }
        user.setDisabled(Boolean.TRUE.equals(disabled) ? 1 : 0);
        userService.updateById(user);
        return Result.ok(Boolean.TRUE.equals(disabled) ? "该用户已被禁用" : "该用户已恢复正常");
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/user/{id}")
    public Result deleteUser(@PathVariable Long id) {
        requireAdmin();
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            return Result.error("不能删除管理员账号");
        }
        userService.removeById(id);
        return Result.ok("删除成功");
    }

    /**
     * 修改失物信息状态（信息审核）
     */
    @PutMapping("/lost/{id}/status")
    public Result updateLostStatus(@PathVariable Long id, @RequestParam String status) {
        requireAdmin();
        LostItem item = lostItemService.getById(id);
        if (item == null) {
            return Result.error("失物信息不存在");
        }
        item.setStatus(status);
        lostItemService.updateById(item);
        return Result.ok("状态已更新");
    }

    /**
     * 修改招领信息状态（信息审核）
     */
    @PutMapping("/found/{id}/status")
    public Result updateFoundStatus(@PathVariable Long id, @RequestParam String status) {
        requireAdmin();
        FoundItem item = foundItemService.getById(id);
        if (item == null) {
            return Result.error("招领信息不存在");
        }
        item.setStatus(status);
        foundItemService.updateById(item);
        return Result.ok("状态已更新");
    }

    /**
     * 数据统计：总量 + 最近6个月发布量
     */
    @GetMapping("/stat")
    public Result stat() {
        requireAdmin();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userCount", userService.count());
        data.put("lostCount", lostItemService.count());
        data.put("foundCount", foundItemService.count());
        data.put("claimCount", claimRecordService.count());

        List<String> months = new ArrayList<>();
        List<Long> lostMonthly = new ArrayList<>();
        List<Long> foundMonthly = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = now.minusMonths(i);
            LocalDateTime start = month.atDay(1).atStartOfDay();
            LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
            months.add(month.getMonthValue() + "月");
            lostMonthly.add(lostItemService.count(new LambdaQueryWrapper<LostItem>()
                    .ge(LostItem::getCreateTime, start).lt(LostItem::getCreateTime, end)));
            foundMonthly.add(foundItemService.count(new LambdaQueryWrapper<FoundItem>()
                    .ge(FoundItem::getCreateTime, start).lt(FoundItem::getCreateTime, end)));
        }
        data.put("months", months);
        data.put("lostMonthly", lostMonthly);
        data.put("foundMonthly", foundMonthly);

        Map<String, Long> categoryStat = new HashMap<>();
        for (LostItem item : lostItemService.list()) {
            if (StringUtils.hasText(item.getCategory())) {
                categoryStat.merge(item.getCategory(), 1L, Long::sum);
            }
        }
        data.put("categoryStat", categoryStat);
        return Result.ok(data);
    }

    private void requireAdmin() {
        if (!UserContext.isAdmin()) {
            throw new BusinessException("只有管理员可以访问该接口");
        }
    }
}
