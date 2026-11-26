package com.gaokao.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    /** 用户名登录 */
    private String username;

    /** 兼容手机号登录 */
    private String phone;

    @NotBlank(message = "密码不能为空")
    private String password;
}
