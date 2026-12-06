package com.campus.canteen.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    @JsonIgnore
    private String openid;
    private String nickname;
    private String avatarUrl;
    private String role;
    private LocalDateTime createdAt;
}
