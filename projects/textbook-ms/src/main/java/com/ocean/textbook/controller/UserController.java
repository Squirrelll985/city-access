package com.ocean.textbook.controller;

import com.ocean.textbook.common.SessionUser;
import com.ocean.textbook.dao.UserDao;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

/**
 * 用户管理与操作日志
 */
@Controller
@RequestMapping("/user")
public class UserController {

    private static final String DEFAULT_PASSWORD = "123456";

    private final UserDao userDao;

    public UserController(UserDao userDao) {
        this.userDao = userDao;
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) String kw, Model model) {
        model.addAttribute("list", userDao.list(kw));
        model.addAttribute("roles", userDao.roles());
        model.addAttribute("kw", kw == null ? "" : kw);
        return "user/list";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer userId,
                       @RequestParam String userName,
                       @RequestParam String realName,
                       @RequestParam int roleId,
                       @RequestParam(required = false) String phone,
                       @RequestParam(defaultValue = "1") int status,
                       RedirectAttributes ra) {
        String md5 = DigestUtils.md5DigestAsHex(DEFAULT_PASSWORD.getBytes(StandardCharsets.UTF_8));
        try {
            if (userId == null) {
                userDao.insert(userName, realName, roleId, phone, md5);
                ra.addFlashAttribute("msg", "用户 " + userName + " 已创建，初始密码 " + DEFAULT_PASSWORD);
            } else {
                userDao.updateUser(userId, realName, roleId, phone, status);
                ra.addFlashAttribute("msg", "用户信息已保存");
            }
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "保存失败：登录账号不能重复");
            ra.addFlashAttribute("fail", true);
        }
        return "redirect:/user/list";
    }

    @GetMapping("/reset/{id}")
    public String reset(@PathVariable int id, RedirectAttributes ra) {
        userDao.resetPassword(id,
                DigestUtils.md5DigestAsHex(DEFAULT_PASSWORD.getBytes(StandardCharsets.UTF_8)));
        ra.addFlashAttribute("msg", "密码已重置为 " + DEFAULT_PASSWORD);
        return "redirect:/user/list";
    }

    @GetMapping("/status")
    public String status(@RequestParam int userId, @RequestParam int status, RedirectAttributes ra) {
        userDao.updateUser(userId, String.valueOf(userDao.find(userId).get("real_name")),
                ((Number) userDao.find(userId).get("role_id")).intValue(),
                String.valueOf(userDao.find(userId).get("phone")), status);
        ra.addFlashAttribute("msg", status == 1 ? "账号已启用" : "账号已停用");
        return "redirect:/user/list";
    }

    @GetMapping("/log")
    public String log(@RequestParam(required = false) String kw, Model model) {
        model.addAttribute("list", userDao.logs(kw));
        model.addAttribute("kw", kw == null ? "" : kw);
        return "user/log";
    }
}
