package com.example.sims.common;

/**
 * 业务异常
 * <p>
 * 当业务规则不满足时（如学号重复、账号已存在）抛出该异常，
 * 由全局异常处理器统一转换成友好的提示信息返回前端。
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
