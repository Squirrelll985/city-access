package com.example.studentmanagement.common;

/** 认证失败（未登录 / Token 失效），返回 401。 */
public class AuthException extends RuntimeException {
    public AuthException(String message) { super(message); }
}
