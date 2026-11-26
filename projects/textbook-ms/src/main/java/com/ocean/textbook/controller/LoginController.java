package com.ocean.textbook.controller;

import com.ocean.textbook.common.SessionUser;
import com.ocean.textbook.dao.UserDao;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 登录、注销与个人密码修改
 */
@Controller
public class LoginController {

    private final UserDao userDao;

    public LoginController(UserDao userDao) {
        this.userDao = userDao;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/doLogin")
    public String doLogin(@RequestParam String userName,
                          @RequestParam String password,
                          HttpServletRequest request,
                          Model model) {
        Map<String, Object> row = userDao.findByUserName(userName);
        if (row == null) {
            model.addAttribute("error", "账号不存在或已被停用");
            return "login";
        }
        String md5 = DigestUtils.md5DigestAsHex(password.getBytes(StandardCharsets.UTF_8));
        if (!md5.equalsIgnoreCase(String.valueOf(row.get("password")))) {
            model.addAttribute("error", "密码不正确，请重新输入");
            return "login";
        }

        SessionUser user = new SessionUser(
                ((Number) row.get("user_id")).intValue(),
                String.valueOf(row.get("user_name")),
                String.valueOf(row.get("real_name")),
                String.valueOf(row.get("role_code")),
                String.valueOf(row.get("role_name")));
        HttpSession session = request.getSession(true);
        session.setAttribute("currentUser", user);

        userDao.log(user.getUserId(), "登录", "用户 " + user.getUserName() + " 登录系统", clientIp(request));
        return "redirect:/index";
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }

    @GetMapping("/profile")
    public String profile() {
        return "profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@RequestParam String oldPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 HttpServletRequest request,
                                 Model model) {
        SessionUser user = (SessionUser) request.getSession().getAttribute("currentUser");
        Map<String, Object> row = userDao.find(user.getUserId());
        String oldMd5 = DigestUtils.md5DigestAsHex(oldPassword.getBytes(StandardCharsets.UTF_8));
        if (!oldMd5.equalsIgnoreCase(String.valueOf(row.get("password")))) {
            model.addAttribute("error", "原密码不正确");
        } else if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的新密码不一致");
        } else if (newPassword.length() < 6) {
            model.addAttribute("error", "新密码长度不能少于 6 位");
        } else {
            userDao.changePassword(user.getUserId(),
                    DigestUtils.md5DigestAsHex(newPassword.getBytes(StandardCharsets.UTF_8)));
            model.addAttribute("msg", "密码已修改，下次登录请使用新密码");
        }
        return "profile";
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}
