package com.campus.lostfound.dto;

import lombok.Data;

/**
 * 修改密码参数
 */
@Data
public class PasswordDTO {

    private String oldPassword;

    private String newPassword;
}
