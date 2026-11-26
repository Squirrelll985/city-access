package com.bs.service.impl;

import com.bs.dao.LoginLogDao;
import com.bs.dao.OperateLogDao;
import com.bs.dao.impl.LoginLogDaoImpl;
import com.bs.dao.impl.OperateLogDaoImpl;
import com.bs.entity.LoginLog;
import com.bs.entity.OperateLog;
import com.bs.entity.User;
import com.bs.service.LogService;
import com.bs.util.DateUtil;
import com.bs.util.PageBean;
import com.bs.util.WebUtil;

import java.util.List;

/**
 * 日志业务实现。
 */
public class LogServiceImpl implements LogService {

    private final LoginLogDao loginLogDao = new LoginLogDaoImpl();
    private final OperateLogDao operateLogDao = new OperateLogDaoImpl();

    @Override
    public void recordLogin(String username, Integer userId, String ip, boolean success, String message) {
        LoginLog log = new LoginLog();
        log.setUsername(WebUtil.trim(username));
        log.setUserId(userId);
        log.setIp(ip);
        log.setStatus(success ? 1 : 0);
        log.setMessage(message);
        log.setLoginTime(DateUtil.now());
        loginLogDao.insert(log);
    }

    @Override
    public PageBean<LoginLog> loginLogPage(String username, int pageNo, int pageSize) {
        int size = pageSize <= 0 ? PageBean.DEFAULT_PAGE_SIZE : pageSize;
        String keyword = WebUtil.trim(username);
        int total = loginLogDao.count(keyword);
        PageBean<LoginLog> bean = new PageBean<LoginLog>(Math.max(pageNo, 1), size, total, null);
        List<LoginLog> list = loginLogDao.findPage(keyword, bean.getStartIndex(), size);
        bean.setList(list);
        return bean;
    }

    @Override
    public void recordOperate(User operator, User target, String operateType, String remark) {
        if (operator == null) {
            return;
        }
        OperateLog log = new OperateLog();
        log.setOperatorId(operator.getId());
        log.setTargetUserId(target == null ? null : target.getId());
        log.setOperateType(operateType);
        log.setRemark(remark);
        log.setOperateTime(DateUtil.now());
        operateLogDao.insert(log);
    }

    @Override
    public PageBean<OperateLog> operateLogPage(String username, int pageNo, int pageSize) {
        int size = pageSize <= 0 ? PageBean.DEFAULT_PAGE_SIZE : pageSize;
        String keyword = WebUtil.trim(username);
        int total = operateLogDao.count(keyword);
        PageBean<OperateLog> bean = new PageBean<OperateLog>(Math.max(pageNo, 1), size, total, null);
        List<OperateLog> list = operateLogDao.findPage(keyword, bean.getStartIndex(), size);
        bean.setList(list);
        return bean;
    }
}
