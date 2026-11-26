package com.bs.dao.impl;

import com.bs.dao.UserDao;
import com.bs.entity.User;
import com.bs.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户数据访问实现，基于 JDBC 直接操作 t_user 表。
 */
public class UserDaoImpl implements UserDao {

    private static final String COLUMNS =
            "id, username, password, salt, real_name, sex, birthday, phone, email, wechat, "
                    + "description, avatar, role, status, reg_date, last_modify_date";

    @Override
    public User findByUsername(String username) {
        String sql = "SELECT " + COLUMNS + " FROM t_user WHERE username = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("按登录名查询用户失败", e);
        }
    }

    @Override
    public User findById(int id) {
        String sql = "SELECT " + COLUMNS + " FROM t_user WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("按编号查询用户失败", e);
        }
    }

    @Override
    public int insert(User user) {
        String sql = "INSERT INTO t_user (username, password, salt, real_name, sex, birthday, phone, email, "
                + "wechat, description, avatar, role, status, reg_date, last_modify_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getSalt());
            ps.setString(4, user.getRealName());
            ps.setString(5, user.getSex());
            ps.setDate(6, user.getBirthday());
            ps.setString(7, user.getPhone());
            ps.setString(8, user.getEmail());
            ps.setString(9, user.getWechat());
            ps.setString(10, user.getDescription());
            ps.setString(11, user.getAvatar());
            ps.setString(12, user.getRole());
            ps.setInt(13, user.getStatus() == null ? 1 : user.getStatus());
            ps.setTimestamp(14, user.getRegDate());
            ps.setTimestamp(15, user.getLastModifyDate());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    user.setId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("新增用户失败", e);
        }
    }

    @Override
    public int update(User user) {
        String sql = "UPDATE t_user SET real_name = ?, sex = ?, birthday = ?, phone = ?, email = ?, "
                + "wechat = ?, description = ?, last_modify_date = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getRealName());
            ps.setString(2, user.getSex());
            ps.setDate(3, user.getBirthday());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getEmail());
            ps.setString(6, user.getWechat());
            ps.setString(7, user.getDescription());
            ps.setTimestamp(8, user.getLastModifyDate());
            ps.setInt(9, user.getId());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改用户资料失败", e);
        }
    }

    @Override
    public int updatePassword(int id, String password, String salt) {
        String sql = "UPDATE t_user SET password = ?, salt = ?, last_modify_date = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, password);
            ps.setString(2, salt);
            ps.setTimestamp(3, new java.sql.Timestamp(System.currentTimeMillis()));
            ps.setInt(4, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改密码失败", e);
        }
    }

    @Override
    public int updateStatus(int id, int status) {
        String sql = "UPDATE t_user SET status = ?, last_modify_date = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, status);
            ps.setTimestamp(2, new java.sql.Timestamp(System.currentTimeMillis()));
            ps.setInt(3, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改用户状态失败", e);
        }
    }

    @Override
    public int updateAvatar(int id, String avatar) {
        String sql = "UPDATE t_user SET avatar = ?, last_modify_date = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, avatar);
            ps.setTimestamp(2, new java.sql.Timestamp(System.currentTimeMillis()));
            ps.setInt(3, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改头像失败", e);
        }
    }

    @Override
    public boolean existsUsername(String username) {
        String sql = "SELECT COUNT(*) FROM t_user WHERE username = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("校验登录名失败", e);
        }
    }

    @Override
    public List<User> findPage(String keyword, String role, int startIndex, int pageSize) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM t_user WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        appendConditions(sql, params, keyword, role);
        sql.append(" ORDER BY id ASC LIMIT ?, ?");
        params.add(startIndex);
        params.add(pageSize);

        List<User> users = new ArrayList<User>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("分页查询用户失败", e);
        }
        return users;
    }

    @Override
    public int count(String keyword, String role) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM t_user WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        appendConditions(sql, params, keyword, role);
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计用户数量失败", e);
        }
    }

    @Override
    public List<User> searchByKeyword(String keyword, int limit) {
        String sql = "SELECT " + COLUMNS + " FROM t_user WHERE status = 1 AND role = 'USER' "
                + "AND (real_name LIKE ? OR description LIKE ? OR username LIKE ?) "
                + "ORDER BY reg_date DESC LIMIT ?";
        String like = "%" + keyword + "%";
        List<User> users = new ArrayList<User>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setInt(4, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("搜索用户失败", e);
        }
        return users;
    }

    @Override
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM t_user";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计用户总数失败", e);
        }
    }

    /** 拼接关键字与角色条件 */
    private void appendConditions(StringBuilder sql, List<Object> params, String keyword, String role) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (username LIKE ? OR real_name LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (role != null && !role.trim().isEmpty()) {
            sql.append(" AND role = ?");
            params.add(role.trim());
        }
    }

    /** 依次绑定参数 */
    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    /** 结果集映射为实体 */
    private User map(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setSalt(rs.getString("salt"));
        user.setRealName(rs.getString("real_name"));
        user.setSex(rs.getString("sex"));
        user.setBirthday(rs.getDate("birthday"));
        user.setPhone(rs.getString("phone"));
        user.setEmail(rs.getString("email"));
        user.setWechat(rs.getString("wechat"));
        user.setDescription(rs.getString("description"));
        user.setAvatar(rs.getString("avatar"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getInt("status"));
        user.setRegDate(rs.getTimestamp("reg_date"));
        user.setLastModifyDate(rs.getTimestamp("last_modify_date"));
        return user;
    }
}
