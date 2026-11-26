package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.BizException;
import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.entity.SysUser;
import com.supermarket.forecast.service.UserService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 用户与角色管理，仅管理员可用。
 */
@Controller
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/user")
    public String page(@RequestParam(defaultValue = "1") long page,
                       @RequestParam(defaultValue = "10") long size,
                       @RequestParam(required = false) String kw,
                       Model model, HttpSession session) {
        if (!SessionUtil.user(session).isAdmin()) {
            throw new BizException("只有管理员可以进行用户管理");
        }
        model.addAttribute("page", userService.page(page, size, kw));
        model.addAttribute("stores", userService.allStores());
        model.addAttribute("kw", kw);
        model.addAttribute("activeMenu", "user");
        return "user";
    }

    @PostMapping("/api/user/save")
    @ResponseBody
    public Result<Void> save(@ModelAttribute SysUser user,
                             @RequestParam(defaultValue = "true") boolean create) {
        userService.save(user, create);
        return Result.ok();
    }

    @PostMapping("/api/user/reset/{id}")
    @ResponseBody
    public Result<Void> reset(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.ok();
    }

    @PostMapping("/api/user/status/{id}")
    @ResponseBody
    public Result<Void> toggle(@PathVariable Long id) {
        userService.toggleStatus(id);
        return Result.ok();
    }
}
