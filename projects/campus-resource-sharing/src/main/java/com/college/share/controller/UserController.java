package com.college.share.controller;

import com.college.share.common.ApiResult;
import com.college.share.dto.LoginResponse;
import com.college.share.service.UserService;
import com.college.share.web.RequestUser;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "用户", description = "当前用户信息")
@SecurityRequirement(name = "bearer-jwt")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResult<LoginResponse.UserBrief> me(HttpServletRequest request) {
        long uid = RequestUser.requireUserId(request);
        return ApiResult.ok(userService.me(uid));
    }
}
