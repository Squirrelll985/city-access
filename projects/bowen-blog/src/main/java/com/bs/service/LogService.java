package com.bs.service;

import com.bs.entity.LoginLog;
import com.bs.entity.OperateLog;
import com.bs.entity.User;
import com.bs.util.PageBean;

/**
 * 日志业务接口：登录日志与操作日志的统一入口。
 */
public interface LogService {

    /** 记录一次登录（成功或失败） */
    void recordLogin(String username, Integer userId, String ip, boolean success, String message);

    /** 分页查询登录日志 */
    PageBean<LoginLog> loginLogPage(String username, int pageNo, int pageSize);

    /** 记录管理员操作日志 */
    void recordOperate(User operator, User target, String operateType, String remark);

    /** 分页查询操作日志 */
    PageBean<OperateLog> operateLogPage(String username, int pageNo, int pageSize);
}
