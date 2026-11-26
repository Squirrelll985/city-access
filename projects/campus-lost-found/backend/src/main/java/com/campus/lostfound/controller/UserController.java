package com.campus.lostfound.controller;

import com.campus.lostfound.common.JwtUtil;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.common.UserContext;
import com.campus.lostfound.dto.LoginDTO;
import com.campus.lostfound.dto.PasswordDTO;
import com.campus.lostfound.dto.RegisterDTO;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.service.UserService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户：登录、注册、个人资料
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource
    private UserService userService;

    @Resource
    private JwtUtil jwtUtil;

    /**
     * 登录：校验用户名密码，成功后签发 JWT 令牌
     */
    @PostMapping("/login")
    public Result login(@RequestBody LoginDTO dto) {
        User user = userService.login(dto.getUsername(), dto.getPassword());
        if (user == null) {
            return Result.error("用户名或密码错误");
        }
        String token = jwtUtil.createToken(user.getUserId(), user.getRole());
        Map<String, Object> data = new HashMap<>(4);
        data.put("token", token);
        data.put("user", user);
        return Result.ok(data);
    }

    /**
     * 注册
     */
    @PostMapping("/register")
    public Result register(@RequestBody RegisterDTO dto) {
        userService.register(dto);
        return Result.ok("注册成功");
    }

    /**
     * 当前登录用户信息
     */
    @GetMapping("/info")
    public Result info() {
        User user = userService.getById(UserContext.getUserId());
        if (user == null) {
            return Result.error("用户不存在");
        }
        return Result.ok(user);
    }

    /**
     * 修改个人资料
     */
    @PutMapping("/profile")
    public Result updateProfile(@RequestBody User user) {
        userService.updateProfile(UserContext.getUserId(), user);
        return Result.ok("个人信息修改成功");
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    public Result changePassword(@RequestBody PasswordDTO dto) {
        userService.changePassword(UserContext.getUserId(), dto.getOldPassword(), dto.getNewPassword());
        return Result.ok("密码修改成功，请重新登录");
    }
}
