package com.bs.dao;

import com.bs.entity.OperateLog;

import java.util.List;

/**
 * 操作日志数据访问接口。
 */
public interface OperateLogDao {

    /** 写入操作日志 */
    int insert(OperateLog log);

    /** 按被操作用户登录名分页查询，keyword 为空表示查询全部 */
    List<OperateLog> findPage(String keyword, int startIndex, int pageSize);

    /** 统计日志数量 */
    int count(String keyword);
}
