package com.supermarket.forecast.common;

/**
 * 业务异常，统一由全局异常处理器转换为提示信息。
 */
public class BizException extends RuntimeException {

    public BizException(String message) {
        super(message);
    }
}
