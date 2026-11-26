package com.smv.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 会员注册参数
 */
@Data
public class RegisterDTO {

    @NotBlank(message = "请输入用户名")
    @Size(min = 4, max = 20, message = "用户名长度为4到20位")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 20, message = "密码长度为6到20位")
    private String password;

    @NotBlank(message = "请输入姓名")
    private String realName;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
