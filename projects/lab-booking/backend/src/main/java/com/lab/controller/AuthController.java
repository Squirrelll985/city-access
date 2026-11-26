package com.lab.controller;

import com.lab.common.Result;
import com.lab.dto.LoginDTO;
import com.lab.dto.PasswordDTO;
import com.lab.dto.ProfileDTO;
import com.lab.dto.RegisterDTO;
import com.lab.entity.SysUser;
import com.lab.service.AuthService;
import com.lab.vo.LoginVO;
import com.lab.vo.MenuVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 认证与个人中心接口
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 注册（角色固定 STUDENT） */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return Result.success();
    }

    /** 登录，返回 token 与用户信息 */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    /** 当前登录用户 */
    @GetMapping("/me")
    public Result<SysUser> me() {
        return Result.success(authService.me());
    }

    /** 修改个人资料 */
    @PutMapping("/profile")
    public Result<SysUser> updateProfile(@Valid @RequestBody ProfileDTO dto) {
        return Result.success(authService.updateProfile(dto));
    }

    /** 修改密码 */
    @PutMapping("/password")
    public Result<Void> updatePassword(@Valid @RequestBody PasswordDTO dto) {
        authService.updatePassword(dto);
        return Result.success();
    }

    /** 当前角色菜单树 */
    @GetMapping("/menus")
    public Result<List<MenuVO>> menus() {
        return Result.success(authService.menus());
    }
}
