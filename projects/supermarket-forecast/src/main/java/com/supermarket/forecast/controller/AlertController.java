package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.config.LoginUser;
import com.supermarket.forecast.service.AlertService;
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
 * 预警中心页面与接口。
 */
@Controller
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/alert")
    public String page(@RequestParam(defaultValue = "1") long page,
                       @RequestParam(defaultValue = "10") long size,
                       @RequestParam(required = false) String alertType,
                       @RequestParam(required = false) Integer status,
                       Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        model.addAttribute("page", alertService.page(page, size, storeId, alertType, status));
        model.addAttribute("summary", alertService.summary(storeId));
        model.addAttribute("alertType", alertType);
        model.addAttribute("status", status);
        model.addAttribute("activeMenu", "alert");
        return "alert";
    }

    @PostMapping("/api/alert/scan")
    @ResponseBody
    public Result<?> scan(HttpSession session) {
        int count = alertService.scan(SessionUtil.storeId(session));
        return Result.ok(count);
    }

    @PostMapping("/api/alert/handle/{id}")
    @ResponseBody
    public Result<Void> handle(@PathVariable Long id, HttpSession session) {
        LoginUser user = SessionUtil.user(session);
        alertService.handle(id, user == null ? "系统" : user.getRealName());
        return Result.ok();
    }
}
