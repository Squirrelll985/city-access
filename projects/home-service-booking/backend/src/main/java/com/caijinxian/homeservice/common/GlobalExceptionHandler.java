package com.caijinxian.homeservice.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 统一异常处理，保证前端始终拿到 {code, message, data} 结构。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ApiResponse<?> handleBiz(BizException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(BindException.class)
    public ApiResponse<?> handleBind(BindException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = fieldError == null ? "参数校验失败" : fieldError.getDefaultMessage();
        return ApiResponse.fail(message);
    }

    @ExceptionHandler(ServletRequestBindingException.class)
    public ApiResponse<?> handleBinding(ServletRequestBindingException e) {
        return ApiResponse.fail(401, "登录状态已失效，请重新登录");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse<?> handleUnreadable(HttpMessageNotReadableException e) {
        return ApiResponse.fail("请求数据格式不正确");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ApiResponse<?> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ApiResponse.fail("参数类型不正确");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ApiResponse<?> handleDenied(AccessDeniedException e) {
        return ApiResponse.fail(403, "没有操作权限");
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<?> handleOther(Exception e) {
        log.error("未处理的接口异常", e);
        return ApiResponse.fail(500, "服务器内部错误，请稍后再试");
    }
}
