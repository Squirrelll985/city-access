package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.miaoqu.common.BizException;
import com.miaoqu.common.Result;
import com.miaoqu.entity.SysAdmin;
import com.miaoqu.entity.SysUser;
import com.miaoqu.service.SysAdminService;
import com.miaoqu.service.SysUserService;
import com.miaoqu.util.JwtUtil;
import com.miaoqu.util.Md5Util;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * 登录注册接口
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private SysUserService userService;

    @Autowired
    private SysAdminService adminService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 前台用户登录
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException("请输入账号和密码");
        }
        SysUser user = userService.getOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username.trim()));
        if (user == null) {
            throw new BizException("账号不存在，请先注册");
        }
        if (!user.getPassword().equals(Md5Util.encrypt(password))) {
            throw new BizException("密码错误，请重新输入");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("该账号已被禁用，请联系管理员");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginTime(LocalDateTime.now());
        userService.updateById(update);
        user.setPassword(null);

        Map<String, Object> data = new HashMap<>(4);
        data.put("token", jwtUtil.createToken(user.getId(), "user"));
        data.put("user", user);
        return Result.success("登录成功", data);
    }

    /**
     * 前台用户注册
     */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        if (!StringUtils.hasText(username) || username.trim().length() < 3) {
            throw new BizException("账号长度不能少于3位");
        }
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new BizException("密码长度不能少于6位");
        }
        long count = userService.count(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username.trim()));
        if (count > 0) {
            throw new BizException("该账号已被注册，请更换一个");
        }
        SysUser user = new SysUser();
        user.setUsername(username.trim());
        user.setPassword(Md5Util.encrypt(password));
        String nickname = body.get("nickname");
        user.setNickname(StringUtils.hasText(nickname) ? nickname : "铲屎官" + username.trim());
        user.setPhone(body.get("phone"));
        user.setGender(0);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setAvatar("/upload/avatar/" + (new Random().nextInt(6) + 1) + ".jpg");
        userService.save(user);

        user.setPassword(null);
        Map<String, Object> data = new HashMap<>(4);
        data.put("token", jwtUtil.createToken(user.getId(), "user"));
        data.put("user", user);
        return Result.success("注册成功", data);
    }

    /**
     * 后台管理员登录
     */
    @PostMapping("/admin/login")
    public Result<Map<String, Object>> adminLogin(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException("请输入账号和密码");
        }
        SysAdmin admin = adminService.getOne(Wrappers.<SysAdmin>lambdaQuery()
                .eq(SysAdmin::getUsername, username.trim()));
        if (admin == null || !admin.getPassword().equals(Md5Util.encrypt(password))) {
            throw new BizException("账号或密码不正确");
        }
        if (admin.getStatus() != null && admin.getStatus() == 0) {
            throw new BizException("该账号已被禁用");
        }
        admin.setPassword(null);
        Map<String, Object> data = new HashMap<>(4);
        data.put("token", jwtUtil.createToken(admin.getId(), "admin"));
        data.put("admin", admin);
        return Result.success("登录成功", data);
    }
}
