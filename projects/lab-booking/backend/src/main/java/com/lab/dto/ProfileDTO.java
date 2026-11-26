package com.lab.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料请求
 */
@Data
public class ProfileDTO {

    @Size(max = 50, message = "真实姓名不能超过 50 个字符")
    private String realName;

    @Size(max = 20, message = "手机号不能超过 20 个字符")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱不能超过 100 个字符")
    private String email;

    @Size(max = 255, message = "头像地址不能超过 255 个字符")
    private String avatar;
}
