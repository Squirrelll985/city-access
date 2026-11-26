package com.gaokao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_\\u4e00-\\u9fa5]{3,20}$", message = "用户名为 3-20 位中文/字母/数字/下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 3, max = 20, message = "密码长度需为 3-20 位")
    private String password;

    private String realName;

    private String phone;

    /** 注册可选角色：STUDENT / PARENT / TEACHER */
    private String role = "STUDENT";

    private String province;

    private Integer score;

    private Integer rankNo;

    private String subjects;
}
