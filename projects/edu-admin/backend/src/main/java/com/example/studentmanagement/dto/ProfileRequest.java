package com.example.studentmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 修改个人资料请求。 */
@Data
public class ProfileRequest {
    @NotBlank(message = "显示名称不能为空")
    private String displayName;
}
