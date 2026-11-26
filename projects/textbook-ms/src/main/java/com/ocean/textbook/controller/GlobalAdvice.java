package com.ocean.textbook.controller;

import com.ocean.textbook.common.SessionUser;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 向所有页面注入当前登录用户，供导航栏与权限判断使用
 */
@ControllerAdvice
public class GlobalAdvice {

    @ModelAttribute("me")
    public SessionUser currentUser(HttpSession session) {
        return (SessionUser) session.getAttribute("currentUser");
    }
}
