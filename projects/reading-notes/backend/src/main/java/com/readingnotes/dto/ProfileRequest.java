package com.readingnotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @NotBlank(message = "昵称不能为空")
        @Size(max = 20, message = "昵称最多 20 个字符")
        String nickname,

        @Size(max = 500, message = "头像地址过长")
        String avatar,

        @Size(max = 100, message = "个性签名最多 100 个字符")
        String bio
) {
}
