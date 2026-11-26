package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.config.LoginUser;
import com.supermarket.forecast.service.ReplenishmentService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 补货建议页面与接口。
 */
@Controller
@RequiredArgsConstructor
public class ReplenishController {

    private final ReplenishmentService replenishmentService;

    @GetMapping("/replenish")
    public String page(@RequestParam(defaultValue = "1") long page,
                       @RequestParam(defaultValue = "10") long size,
                       @RequestParam(required = false) String status,
                       Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        model.addAttribute("page", replenishmentService.page(page, size, storeId, status));
        model.addAttribute("summary", replenishmentService.summary(storeId));
        model.addAttribute("status", status);
        model.addAttribute("activeMenu", "replenish");
        return "replenish";
    }

    @PostMapping("/api/replenish/generate")
    @ResponseBody
    public Result<?> generate(HttpSession session) {
        LoginUser user = SessionUtil.user(session);
        return Result.ok(replenishmentService.generate(SessionUtil.storeId(session),
                user == null ? "系统" : user.getRealName()));
    }

    @PostMapping("/api/replenish/confirm/{id}")
    @ResponseBody
    public Result<Void> confirm(@PathVariable Long id, HttpSession session) {
        LoginUser user = SessionUtil.user(session);
        replenishmentService.confirm(id, user == null ? "系统" : user.getRealName());
        return Result.ok();
    }

    @PostMapping("/api/replenish/cancel/{id}")
    @ResponseBody
    public Result<Void> cancel(@PathVariable Long id) {
        replenishmentService.cancel(id);
        return Result.ok();
    }
}
