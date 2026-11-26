package com.labsafety.qa.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "请输入用户名")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "用户名为4~20位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请输入昵称")
    @Size(min = 2, max = 20, message = "昵称长度应为2~20个字符")
    private String nickname;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 32, message = "密码长度应为6~32位")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "密码必须同时包含字母和数字")
    private String password;

    @NotBlank(message = "请再次输入密码")
    private String confirmPassword;
}
