package com.example.sims.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求参数
 */
public class LoginDTO {

    @NotBlank(message = "请输入登录账号")
    private String username;

    @NotBlank(message = "请输入登录密码")
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
