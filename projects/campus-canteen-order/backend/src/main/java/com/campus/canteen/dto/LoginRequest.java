package com.campus.canteen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    /**
     * 微信 wx.login 的 code；演示可用 dev-staff 进入食堂人员账号（需库中预置 staff_dev_openid）。
     */
    @NotBlank(message = "code 不能为空")
    private String code;
}
