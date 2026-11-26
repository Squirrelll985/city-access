package com.example.cloudmall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class RegisterDTO {

    @NotBlank(message = "请输入账号")
    @Size(min = 3, max = 20, message = "账号长度需为 3-20 位")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 20, message = "密码长度需为 6-20 位")
    private String password;

    @Size(max = 20, message = "昵称最多 20 个字符")
    private String nickname;

    private String phone;
}
