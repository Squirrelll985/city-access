package com.material.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UserSaveRequest {
    private Long id;
    @NotBlank(message = "用户名不能为空")
    @Size(max = 64)
    private String username;
    /** 新建时必填 */
    private String password;
    private String realName;
    private Integer gender;
    private String phone;
    private String email;
    private String department;
    private Integer status;
    private List<Long> roleIds;
}
