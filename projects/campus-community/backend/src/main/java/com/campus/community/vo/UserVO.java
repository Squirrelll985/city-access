package com.campus.community.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String email;
    private String phone;
    private String roleType;
    private Integer status;
    private LocalDateTime createTime;
    private List<String> roles;
    private List<String> permissions;
}
