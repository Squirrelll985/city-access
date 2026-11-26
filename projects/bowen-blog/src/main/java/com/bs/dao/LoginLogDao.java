package com.bs.dao;

import com.bs.entity.LoginLog;

import java.util.List;

/**
 * 登录日志数据访问接口。
 */
public interface LoginLogDao {

    /** 写入登录日志 */
    int insert(LoginLog log);

    /** 按登录名分页查询，keyword 为空表示查询全部 */
    List<LoginLog> findPage(String keyword, int startIndex, int pageSize);

    /** 统计日志数量 */
    int count(String keyword);
}
