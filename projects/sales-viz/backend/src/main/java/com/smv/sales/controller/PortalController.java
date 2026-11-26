package com.smv.sales.controller;

import com.smv.sales.common.PageResult;
import com.smv.sales.common.Result;
import com.smv.sales.common.UserContext;
import com.smv.sales.dto.*;
import com.smv.sales.entity.Notice;
import com.smv.sales.service.*;
import com.smv.sales.vo.OrderVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户端（前台商城）接口
 */
@RestController
@RequestMapping("/api/portal")
@RequiredArgsConstructor
public class PortalController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final CartService cartService;
    private final OrderService orderService;
    private final NoticeService noticeService;
    private final UserService userService;

    /** 首页聚合数据 */
    @GetMapping("/home/index")
    public Result<Map<String, Object>> home() {
        Map<String, Object> data = new HashMap<>();
        data.put("banners", List.of(
                Map.of("title", "生鲜专场 满99减10", "subtitle", "每日清晨到店，冷链直配"),
                Map.of("title", "会员日 双倍积分", "subtitle", "每月8日、18日会员专享"),
                Map.of("title", "家电焕新季", "subtitle", "以旧换新最高补贴300元")
        ));
        data.put("categories", categoryService.listEnabled());
        data.put("recommend", productService.recommend(8));
        data.put("notices", noticeService.listPublished(4));
        return Result.ok(data);
    }

    @GetMapping("/category/list")
    public Result<List<?>> categories() {
        return Result.ok(categoryService.listEnabled());
    }

    @GetMapping("/product/page")
    public Result<PageResult<Map<String, Object>>> productPage(ProductQueryDTO query) {
        query.setStatus(1);
        return Result.ok(productService.pageProducts(query));
    }

    @GetMapping("/product/{id}")
    public Result<Map<String, Object>> productDetail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    @GetMapping("/product/recommend")
    public Result<List<Map<String, Object>>> recommend(@RequestParam(defaultValue = "6") int limit) {
        return Result.ok(productService.recommend(limit));
    }

    @GetMapping("/notice/list")
    public Result<List<Notice>> notices() {
        return Result.ok(noticeService.listPublished(10));
    }

    // ---------------- 购物车 ----------------
    @GetMapping("/cart/list")
    public Result<List<Map<String, Object>>> cartList() {
        return Result.ok(cartService.listByUser(UserContext.userId()));
    }

    @PostMapping("/cart/add")
    public Result<Void> cartAdd(@RequestBody @Valid CartDTO dto) {
        cartService.add(UserContext.userId(), dto);
        return Result.ok("已加入购物车", null);
    }

    @PutMapping("/cart/update")
    public Result<Void> cartUpdate(@RequestBody Map<String, Object> body) {
        Long cartId = Long.valueOf(String.valueOf(body.get("id")));
        Integer quantity = Integer.valueOf(String.valueOf(body.get("quantity")));
        cartService.updateQuantity(UserContext.userId(), cartId, quantity);
        return Result.ok();
    }

    @DeleteMapping("/cart/{id}")
    public Result<Void> cartRemove(@PathVariable Long id) {
        cartService.remove(UserContext.userId(), id);
        return Result.ok();
    }

    @DeleteMapping("/cart/clear")
    public Result<Void> cartClear() {
        cartService.clear(UserContext.userId());
        return Result.ok();
    }

    @GetMapping("/cart/count")
    public Result<Long> cartCount() {
        return Result.ok(cartService.countByUser(UserContext.userId()));
    }

    // ---------------- 订单 ----------------
    @PostMapping("/order/create")
    public Result<Long> createOrder(@RequestBody @Valid OrderCreateDTO dto) {
        return Result.ok("下单成功", orderService.create(UserContext.userId(), dto));
    }

    @GetMapping("/order/page")
    public Result<PageResult<OrderVO>> myOrders(OrderQueryDTO query) {
        return Result.ok(orderService.pageMy(UserContext.userId(), query));
    }

    @GetMapping("/order/{id}")
    public Result<OrderVO> orderDetail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, UserContext.userId()));
    }

    @PostMapping("/order/pay/{id}")
    public Result<Void> pay(@PathVariable Long id, @RequestParam(required = false) Integer payType) {
        orderService.pay(id, UserContext.userId(), payType);
        return Result.ok("支付成功", null);
    }

    @PostMapping("/order/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(id, UserContext.userId());
        return Result.ok("订单已取消", null);
    }

    @PostMapping("/order/confirm/{id}")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirm(id, UserContext.userId());
        return Result.ok("确认收货成功", null);
    }

    @GetMapping("/order/count")
    public Result<Map<String, Object>> orderCount() {
        Long userId = UserContext.userId();
        Map<String, Object> data = new HashMap<>();
        data.put("unpaid", orderService.countByStatus(userId, 0));
        data.put("undelivered", orderService.countByStatus(userId, 1));
        data.put("unreceived", orderService.countByStatus(userId, 2));
        data.put("finished", orderService.countByStatus(userId, 3));
        return Result.ok(data);
    }

    // ---------------- 个人中心 ----------------
    @GetMapping("/user/info")
    public Result<?> info() {
        return Result.ok(userService.getInfo(UserContext.userId()));
    }

    @PutMapping("/user/info")
    public Result<Void> updateInfo(@RequestBody SysUserBody body) {
        com.smv.sales.entity.SysUser user = new com.smv.sales.entity.SysUser();
        user.setRealName(body.realName);
        user.setPhone(body.phone);
        user.setEmail(body.email);
        user.setGender(body.gender);
        user.setAvatar(body.avatar);
        userService.updateInfo(UserContext.userId(), user);
        return Result.ok("保存成功", null);
    }

    @PutMapping("/user/password")
    public Result<Void> changePassword(@RequestBody @Valid PasswordDTO dto) {
        userService.changePassword(UserContext.userId(), dto);
        return Result.ok("密码修改成功", null);
    }

    /**
     * 个人资料提交结构
     */
    public static class SysUserBody {
        public String realName;
        public String phone;
        public String email;
        public Integer gender;
        public String avatar;
    }
}
