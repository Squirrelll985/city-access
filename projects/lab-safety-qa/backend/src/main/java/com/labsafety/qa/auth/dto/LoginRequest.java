package com.labsafety.qa.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "请输入账号")
    @Size(min = 4, max = 32, message = "账号长度应为4~32位")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 32, message = "密码长度应为6~32位")
    private String password;

    @Pattern(regexp = "ADMIN|USER", message = "登录角色不合法")
    private String role = "USER";
}
