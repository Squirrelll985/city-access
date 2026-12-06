package com.classlibrary.dao;

import com.classlibrary.model.Admin;
import com.classlibrary.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 管理员数据访问层
 */
public class AdminDao {

    /**
     * 根据用户名和密码查询管理员
     */
    public Admin findByUsernameAndPassword(String username, String password) throws SQLException {
        String sql = "SELECT id, username, password, created_at FROM admin WHERE username = ? AND password = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setString(2, password);
            rs = ps.executeQuery();
            if (rs.next()) {
                Admin admin = new Admin();
                admin.setId(rs.getInt("id"));
                admin.setUsername(rs.getString("username"));
                admin.setPassword(rs.getString("password"));
                if (rs.getTimestamp("created_at") != null) {
                    admin.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                }
                return admin;
            }
            return null;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }
}
