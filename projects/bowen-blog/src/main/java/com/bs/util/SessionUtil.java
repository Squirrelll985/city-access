package com.bs.util;

import com.bs.entity.User;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 会话工具类：统一读取当前登录用户，避免各 Servlet 重复编写类型转换代码。
 */
public final class SessionUtil {

    /** 会话中保存登录用户的属性名 */
    public static final String LOGIN_USER = "loginUser";

    private SessionUtil() {
    }

    /**
     * 获取当前登录用户，未登录返回 null。
     */
    public static User getLoginUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(LOGIN_USER);
        return value instanceof User ? (User) value : null;
    }

    /** 是否已经登录 */
    public static boolean isLogin(HttpServletRequest request) {
        return getLoginUser(request) != null;
    }

    /** 当前用户是否为管理员 */
    public static boolean isAdmin(HttpServletRequest request) {
        User user = getLoginUser(request);
        return user != null && user.isAdmin();
    }

    /** 登录成功后写入会话 */
    public static void setLoginUser(HttpServletRequest request, User user) {
        request.getSession().setAttribute(LOGIN_USER, user);
    }

    /** 修改资料后刷新会话中的用户对象 */
    public static void refreshLoginUser(HttpServletRequest request, User user) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(LOGIN_USER, user);
        }
    }
}
