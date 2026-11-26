package com.labsafety.qa.auth.dto;

import com.labsafety.qa.auth.entity.SysUser;

import java.time.LocalDateTime;

public record UserVO(Long id, String username, String nickname, String role, String avatar,
                     LocalDateTime createdAt) {

    public static UserVO from(SysUser user) {
        return new UserVO(user.getId(), user.getUsername(), user.getNickname(), user.getRoleCode(),
                user.getAvatar(), user.getCreatedAt());
    }
}
