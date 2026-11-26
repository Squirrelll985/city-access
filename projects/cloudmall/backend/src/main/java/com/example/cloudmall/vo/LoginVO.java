package com.example.cloudmall.vo;

import com.example.cloudmall.entity.User;
import lombok.Data;

@Data
public class LoginVO {

    private String token;

    private User user;

    public LoginVO() {
    }

    public LoginVO(String token, User user) {
        this.token = token;
        this.user = user;
    }
}
