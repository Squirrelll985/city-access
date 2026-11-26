package com.bs.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 登录日志实体类，对应数据表 t_login_log。
 * 每一次登录成功或失败都会生成一条记录。
 */
public class LoginLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日志编号 */
    private Integer id;
    /** 用户编号，登录失败且用户不存在时为空 */
    private Integer userId;
    /** 登录名 */
    private String username;
    /** 客户端 IP */
    private String ip;
    /** 结果：1 成功，0 失败 */
    private Integer status;
    /** 结果说明 */
    private String message;
    /** 登录时间 */
    private Timestamp loginTime;

    public LoginLog() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Timestamp getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(Timestamp loginTime) {
        this.loginTime = loginTime;
    }
}
