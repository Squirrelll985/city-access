package com.bs.service;

/**
 * 业务异常：由服务层抛出，携带可直接展示给用户的提示信息。
 */
public class ServiceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
