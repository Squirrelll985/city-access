package com.labsafety.qa.auth.controller;

import com.labsafety.qa.auth.dto.ProfileVO;
import com.labsafety.qa.auth.service.AuthService;
import com.labsafety.qa.common.ApiResponse;
import com.labsafety.qa.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeController {

    private final AuthService authService;

    public MeController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public ApiResponse<ProfileVO> profile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(authService.profile(principal));
    }
}
