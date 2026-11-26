package com.example.studentmanagement.common;

/** 权限不足，返回 403。 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
