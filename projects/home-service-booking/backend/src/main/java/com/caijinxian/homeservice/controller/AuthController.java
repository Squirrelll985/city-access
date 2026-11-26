package com.caijinxian.homeservice.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.caijinxian.homeservice.common.ApiResponse;
import com.caijinxian.homeservice.entity.User;
import com.caijinxian.homeservice.mapper.UserMapper;
import com.caijinxian.homeservice.security.Token;
import lombok.Data;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录、注册与当前用户信息。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final Token token;

    public AuthController(UserMapper userMapper, BCryptPasswordEncoder passwordEncoder, Token token) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.token = token;
    }

    @PostMapping("/login")
    public ApiResponse<?> login(@Valid @RequestBody LoginForm form) {
        User user = userMapper.selectOne(
                new QueryWrapper<User>().eq("username", form.getUsername().trim()));
        if (user == null || !passwordEncoder.matches(form.getPassword(), user.getPassword())) {
            return ApiResponse.fail("用户名或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            return ApiResponse.fail("该账号已被禁用");
        }
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("token", token.create(user.getId(), user.getRole()));
        data.put("user", user);
        return ApiResponse.ok(data);
    }

    @PostMapping("/register")
    public ApiResponse<?> register(@Valid @RequestBody RegisterForm form) {
        String username = form.getUsername().trim();
        Long exists = userMapper.selectCount(new QueryWrapper<User>().eq("username", username));
        if (exists != null && exists > 0) {
            return ApiResponse.fail("用户名已存在");
        }
        if (form.getPhone() != null && !form.getPhone().isEmpty()
                && !form.getPhone().matches("^[0-9-]{6,20}$")) {
            return ApiResponse.fail("联系电话格式不正确");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setPhone(form.getPhone());
        user.setRole("USER");
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);
        return ApiResponse.ok(user);
    }

    @GetMapping("/profile")
    public ApiResponse<?> profile(@RequestAttribute("userId") Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return ApiResponse.fail("用户不存在");
        }
        return ApiResponse.ok(user);
    }

    @Data
    static class LoginForm {
        @NotBlank(message = "请输入用户名")
        private String username;

        @NotBlank(message = "请输入密码")
        private String password;
    }

    @Data
    static class RegisterForm {
        @NotBlank(message = "请输入用户名")
        @Size(min = 3, max = 30, message = "用户名长度需要在 3 到 30 个字符之间")
        private String username;

        @NotBlank(message = "请输入密码")
        @Size(min = 6, max = 32, message = "密码长度需要在 6 到 32 个字符之间")
        private String password;

        private String phone;
    }
}
