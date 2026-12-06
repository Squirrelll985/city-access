package com.classlibrary.service;

import com.classlibrary.dao.AdminDao;
import com.classlibrary.model.Admin;

import java.sql.SQLException;

/**
 * 管理员业务逻辑层
 */
public class AdminService {

    private final AdminDao adminDao = new AdminDao();

    /**
     * 管理员登录验证
     */
    public Admin login(String username, String password) throws SQLException {
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            return null;
        }
        return adminDao.findByUsernameAndPassword(username.trim(), password.trim());
    }
}
