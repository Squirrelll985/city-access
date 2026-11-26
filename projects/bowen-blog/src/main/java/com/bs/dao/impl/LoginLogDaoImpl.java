package com.bs.dao.impl;

import com.bs.dao.LoginLogDao;
import com.bs.entity.LoginLog;
import com.bs.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 登录日志数据访问实现。
 */
public class LoginLogDaoImpl implements LoginLogDao {

    @Override
    public int insert(LoginLog log) {
        String sql = "INSERT INTO t_login_log (user_id, username, ip, status, message, login_time) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (log.getUserId() == null) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, log.getUserId());
            }
            ps.setString(2, log.getUsername());
            ps.setString(3, log.getIp());
            ps.setInt(4, log.getStatus() == null ? 0 : log.getStatus());
            ps.setString(5, log.getMessage());
            ps.setTimestamp(6, log.getLoginTime());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("写入登录日志失败", e);
        }
    }

    @Override
    public List<LoginLog> findPage(String keyword, int startIndex, int pageSize) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, user_id, username, ip, status, message, login_time FROM t_login_log WHERE 1 = 1");
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND username LIKE ?");
        }
        sql.append(" ORDER BY login_time DESC, id DESC LIMIT ?, ?");

        List<LoginLog> logs = new ArrayList<LoginLog>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            if (keyword != null && !keyword.trim().isEmpty()) {
                ps.setString(index++, "%" + keyword.trim() + "%");
            }
            ps.setInt(index++, startIndex);
            ps.setInt(index, pageSize);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("分页查询登录日志失败", e);
        }
        return logs;
    }

    @Override
    public int count(String keyword) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM t_login_log WHERE 1 = 1");
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND username LIKE ?");
        }
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (keyword != null && !keyword.trim().isEmpty()) {
                ps.setString(1, "%" + keyword.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计登录日志数量失败", e);
        }
    }

    private LoginLog map(ResultSet rs) throws SQLException {
        LoginLog log = new LoginLog();
        log.setId(rs.getInt("id"));
        int userId = rs.getInt("user_id");
        log.setUserId(rs.wasNull() ? null : userId);
        log.setUsername(rs.getString("username"));
        log.setIp(rs.getString("ip"));
        log.setStatus(rs.getInt("status"));
        log.setMessage(rs.getString("message"));
        log.setLoginTime(rs.getTimestamp("login_time"));
        return log;
    }
}
