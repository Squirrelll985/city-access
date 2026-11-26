package com.supermarket.forecast.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/**
 * 全局异常处理。接口请求统一返回 JSON，页面请求跳转到提示页。
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public Object handleBiz(HttpServletRequest request, BizException e) {
        log.warn("业务异常：{}", e.getMessage());
        return render(request, e.getMessage());
    }

    @ExceptionHandler(BindException.class)
    public Object handleBind(HttpServletRequest request, BindException e) {
        String msg = e.getBindingResult().getFieldErrors().isEmpty()
                ? "请求参数不正确"
                : e.getBindingResult().getFieldErrors().get(0).getDefaultMessage();
        return render(request, msg);
    }

    @ExceptionHandler(Exception.class)
    public Object handleOther(HttpServletRequest request, Exception e) {
        log.error("系统异常", e);
        return render(request, "系统繁忙，请稍后重试");
    }

    private Object render(HttpServletRequest request, String msg) {
        if (request.getRequestURI().startsWith("/api/")) {
            return ResponseEntity.ok(Result.fail(msg));
        }
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("message", msg);
        return mv;
    }
}
