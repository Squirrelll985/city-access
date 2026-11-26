package com.smv.sales.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smv.sales.common.PageResult;
import com.smv.sales.common.Result;
import com.smv.sales.common.UserContext;
import com.smv.sales.dto.*;
import com.smv.sales.entity.*;
import com.smv.sales.service.*;
import com.smv.sales.vo.OrderVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员端接口
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final CategoryService categoryService;
    private final ProductService productService;
    private final OrderService orderService;
    private final NoticeService noticeService;
    private final StatsService statsService;
    private final com.smv.sales.mapper.StockLogMapper stockLogMapper;

    // ---------------- 会员管理 ----------------
    @GetMapping("/user/page")
    public Result<PageResult<Map<String, Object>>> userPage(@RequestParam(defaultValue = "1") Integer pageNum,
                                                           @RequestParam(defaultValue = "10") Integer pageSize,
                                                           String keyword, String role, Integer status) {
        return Result.ok(userService.pageUsers(pageNum, pageSize, keyword, role, status));
    }

    @PostMapping("/user/save")
    public Result<Map<String, Object>> userSave(@RequestBody SysUser user) {
        return Result.ok("保存成功", userService.adminSave(user));
    }

    @PutMapping("/user/status/{id}")
    public Result<Void> userStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.changeStatus(id, status);
        return Result.ok();
    }

    @PutMapping("/user/reset/{id}")
    public Result<Void> resetPassword(@PathVariable Long id,
                                      @RequestParam(defaultValue = "123456") String password) {
        userService.resetPassword(id, password);
        return Result.ok("密码已重置", null);
    }

    @DeleteMapping("/user/{id}")
    public Result<Void> userDelete(@PathVariable Long id) {
        userService.removeUser(id);
        return Result.ok();
    }

    // ---------------- 分类管理 ----------------
    @GetMapping("/category/list")
    public Result<List<Map<String, Object>>> categoryList() {
        return Result.ok(categoryService.listWithCount());
    }

    @PostMapping("/category/save")
    public Result<Void> categorySave(@RequestBody Category category) {
        categoryService.saveCategory(category);
        return Result.ok("保存成功", null);
    }

    @DeleteMapping("/category/{id}")
    public Result<Void> categoryDelete(@PathVariable Long id) {
        categoryService.removeCategory(id);
        return Result.ok();
    }

    // ---------------- 商品管理 ----------------
    @GetMapping("/product/page")
    public Result<PageResult<Map<String, Object>>> productPage(ProductQueryDTO query) {
        return Result.ok(productService.pageProducts(query));
    }

    @GetMapping("/product/{id}")
    public Result<Map<String, Object>> productDetail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    @PostMapping("/product/save")
    public Result<Void> productSave(@RequestBody Product product) {
        productService.saveProduct(product);
        return Result.ok("保存成功", null);
    }

    @PutMapping("/product/status/{id}")
    public Result<Void> productStatus(@PathVariable Long id, @RequestParam Integer status) {
        productService.changeStatus(id, status);
        return Result.ok();
    }

    @PutMapping("/product/stock/{id}")
    public Result<Void> productStock(@PathVariable Long id,
                                     @RequestParam Integer quantity,
                                     @RequestParam(defaultValue = "1") Integer type,
                                     @RequestParam(required = false) String remark) {
        productService.adjustStock(id, quantity, type, remark, "管理员");
        return Result.ok("库存已更新", null);
    }

    // ---------------- 订单管理 ----------------
    @GetMapping("/order/page")
    public Result<PageResult<OrderVO>> orderPage(OrderQueryDTO query) {
        return Result.ok(orderService.pageAll(query));
    }

    @GetMapping("/order/{id}")
    public Result<OrderVO> orderDetail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, null));
    }

    @PutMapping("/order/deliver/{id}")
    public Result<Void> deliver(@PathVariable Long id) {
        orderService.deliver(id, "管理员");
        return Result.ok("已发货", null);
    }

    @PutMapping("/order/cancel/{id}")
    public Result<Void> orderCancel(@PathVariable Long id,
                                    @RequestParam(required = false) String reason) {
        orderService.adminCancel(id, reason);
        return Result.ok("订单已取消", null);
    }

    // ---------------- 公告管理 ----------------
    @GetMapping("/notice/page")
    public Result<PageResult<Notice>> noticePage(@RequestParam(defaultValue = "1") Integer pageNum,
                                                 @RequestParam(defaultValue = "10") Integer pageSize,
                                                 String keyword) {
        Page<Notice> page = noticeService.page(new Page<>(pageNum, pageSize),
                Wrappers.<Notice>lambdaQuery()
                        .like(keyword != null && !keyword.isEmpty(), Notice::getTitle, keyword)
                        .orderByDesc(Notice::getId));
        return Result.ok(new PageResult<>(page.getTotal(), page.getRecords()));
    }

    @PostMapping("/notice/save")
    public Result<Void> noticeSave(@RequestBody Notice notice) {
        if (notice.getStatus() == null) {
            notice.setStatus(0);
        }
        noticeService.saveOrUpdate(notice);
        return Result.ok("保存成功", null);
    }

    @PutMapping("/notice/publish/{id}")
    public Result<Void> noticePublish(@PathVariable Long id) {
        noticeService.publish(id);
        return Result.ok("已发布", null);
    }

    @DeleteMapping("/notice/{id}")
    public Result<Void> noticeDelete(@PathVariable Long id) {
        noticeService.removeById(id);
        return Result.ok();
    }

    // ---------------- 库存流水 ----------------
    @GetMapping("/stock/log/page")
    public Result<PageResult<StockLog>> stockLogPage(@RequestParam(defaultValue = "1") Integer pageNum,
                                                     @RequestParam(defaultValue = "10") Integer pageSize,
                                                     String keyword,
                                                     Integer type) {
        Page<StockLog> page = stockLogMapper.selectPage(new Page<>(pageNum, pageSize),
                Wrappers.<StockLog>lambdaQuery()
                        .like(keyword != null && !keyword.isEmpty(), StockLog::getProductName, keyword)
                        .eq(type != null, StockLog::getType, type)
                        .orderByDesc(StockLog::getId));
        return Result.ok(new PageResult<>(page.getTotal(), page.getRecords()));
    }

    // ---------------- 数据统计 ----------------
    @GetMapping("/stats/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statsService.overview());
    }

    @GetMapping("/stats/salesTrend")
    public Result<List<Map<String, Object>>> salesTrend(@RequestParam(defaultValue = "30") int days) {
        return Result.ok(statsService.salesTrend(days));
    }

    @GetMapping("/stats/categorySales")
    public Result<List<Map<String, Object>>> categorySales() {
        return Result.ok(statsService.categorySales());
    }

    @GetMapping("/stats/topProducts")
    public Result<List<Map<String, Object>>> topProducts(@RequestParam(defaultValue = "8") int limit) {
        return Result.ok(statsService.topProducts(limit));
    }

    @GetMapping("/stats/orderStatus")
    public Result<List<Map<String, Object>>> orderStatus() {
        return Result.ok(statsService.orderStatus());
    }

    @GetMapping("/stats/payType")
    public Result<List<Map<String, Object>>> payType() {
        return Result.ok(statsService.payType());
    }

    @GetMapping("/stats/hourly")
    public Result<List<Map<String, Object>>> hourly() {
        return Result.ok(statsService.hourly());
    }

    @GetMapping("/stats/memberGrowth")
    public Result<List<Map<String, Object>>> memberGrowth(@RequestParam(defaultValue = "6") int months) {
        return Result.ok(statsService.memberGrowth(months));
    }

    @GetMapping("/stats/stockWarn")
    public Result<List<Map<String, Object>>> stockWarn(@RequestParam(defaultValue = "8") int limit) {
        return Result.ok(statsService.stockWarn(limit));
    }

    /** 大屏聚合接口，一次取回全部图表数据 */
    @GetMapping("/stats/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Map<String, Object> data = new HashMap<>();
        data.put("overview", statsService.overview());
        data.put("trend", statsService.salesTrend(30));
        data.put("category", statsService.categorySales());
        data.put("top", statsService.topProducts(8));
        data.put("status", statsService.orderStatus());
        data.put("payType", statsService.payType());
        data.put("hourly", statsService.hourly());
        data.put("member", statsService.memberGrowth(6));
        data.put("warn", statsService.stockWarn(6));
        return Result.ok(data);
    }
}
