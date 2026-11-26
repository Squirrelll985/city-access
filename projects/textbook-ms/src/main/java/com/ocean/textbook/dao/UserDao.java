package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * 用户与操作日志数据访问
 */
@Repository
public class UserDao extends BaseDao {

    public Map<String, Object> findByUserName(String userName) {
        return queryOne("""
                SELECT u.*, r.role_code, r.role_name
                  FROM t_user u JOIN t_role r ON u.role_id = r.role_id
                 WHERE u.user_name = ? AND u.status = 1
                """, userName);
    }

    public List<Map<String, Object>> list(String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT u.user_id, u.user_name, u.real_name, u.phone, u.status,
                       DATE_FORMAT(u.create_time, '%Y-%m-%d %H:%i') AS create_time_str,
                       r.role_id, r.role_name, r.role_code
                  FROM t_user u JOIN t_role r ON u.role_id = r.role_id
                 WHERE 1 = 1
                """);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (u.user_name LIKE ? OR u.real_name LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
        }
        sql.append(" ORDER BY u.user_id");
        return query(sql.toString(), args.toArray());
    }

    public Map<String, Object> find(int userId) {
        return queryOne("SELECT * FROM t_user WHERE user_id = ?", userId);
    }

    public List<Map<String, Object>> roles() {
        return query("SELECT * FROM t_role ORDER BY role_id");
    }

    public int insert(String userName, String realName, int roleId, String phone, String md5) {
        return update("""
                INSERT INTO t_user(user_name, password, real_name, role_id, phone, status)
                VALUES (?, ?, ?, ?, ?, 1)
                """, userName, md5, realName, roleId, phone);
    }

    public int updateUser(int userId, String realName, int roleId, String phone, int status) {
        return update("UPDATE t_user SET real_name = ?, role_id = ?, phone = ?, status = ? WHERE user_id = ?",
                realName, roleId, phone, status, userId);
    }

    public int resetPassword(int userId, String md5) {
        return update("UPDATE t_user SET password = ? WHERE user_id = ?", md5, userId);
    }

    public int changePassword(int userId, String md5) {
        return update("UPDATE t_user SET password = ? WHERE user_id = ?", md5, userId);
    }

    /** 记录操作日志 */
    public void log(Integer userId, String module, String action, String ip) {
        update("INSERT INTO t_oper_log(user_id, module, action, ip) VALUES (?, ?, ?, ?)",
                userId, module, action, ip);
    }

    public List<Map<String, Object>> logs(String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT l.op_id, l.module, l.action, l.ip,
                       DATE_FORMAT(l.op_time, '%Y-%m-%d %H:%i:%s') AS op_time_str,
                       u.real_name, u.user_name
                  FROM t_oper_log l LEFT JOIN t_user u ON l.user_id = u.user_id
                 WHERE 1 = 1
                """);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (l.module LIKE ? OR l.action LIKE ? OR u.real_name LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
            args.add(like(keyword));
        }
        sql.append(" ORDER BY l.op_time DESC, l.op_id DESC LIMIT 200");
        return query(sql.toString(), args.toArray());
    }
}
