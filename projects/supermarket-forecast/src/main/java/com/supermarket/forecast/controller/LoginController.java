package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.config.LoginInterceptor;
import com.supermarket.forecast.config.LoginUser;
import com.supermarket.forecast.service.StoreService;
import com.supermarket.forecast.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 登录、注销与门店切换。
 */
@Controller
@RequiredArgsConstructor
public class LoginController {

    private final UserService userService;
    private final StoreService storeService;

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (SessionUtil.user(session) != null) {
            return "redirect:/";
        }
        return "login";
    }

    @PostMapping("/doLogin")
    public String doLogin(@RequestParam String username,
                          @RequestParam String password,
                          HttpSession session,
                          Model model) {
        try {
            userService.login(username.trim(), password, session);
            return "redirect:/";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            return "login";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    /** 管理员在顶栏切换当前门店。 */
    @GetMapping("/store/switch")
    public String switchStore(@RequestParam Long storeId, HttpServletRequest request) {
        LoginUser user = SessionUtil.user(request.getSession());
        if (user != null && user.isAdmin()) {
            SessionUtil.switchStore(request.getSession(), storeId);
        }
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer == null ? "/" : referer);
    }

    @PostMapping("/api/user/password")
    @ResponseBody
    public Result<Void> changePassword(@RequestParam String oldPassword,
                                       @RequestParam String newPassword,
                                       HttpSession session) {
        LoginUser user = SessionUtil.user(session);
        userService.changePassword(user.getId(), oldPassword, newPassword);
        return Result.ok();
    }

    @GetMapping("/api/store/list")
    @ResponseBody
    public Result<?> storeList() {
        return Result.ok(storeService.listAll());
    }

    @GetMapping("/profile")
    public String profile(Model model, HttpSession session) {
        model.addAttribute("user", SessionUtil.user(session));
        return "profile";
    }

    @GetMapping("/api/session/user")
    @ResponseBody
    public Result<?> sessionUser(HttpSession session) {
        return Result.ok(session.getAttribute(LoginInterceptor.SESSION_KEY));
    }
}
