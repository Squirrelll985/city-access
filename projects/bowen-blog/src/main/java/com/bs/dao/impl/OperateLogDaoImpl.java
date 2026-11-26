package com.bs.dao.impl;

import com.bs.dao.OperateLogDao;
import com.bs.entity.OperateLog;
import com.bs.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志数据访问实现。
 */
public class OperateLogDaoImpl implements OperateLogDao {

    private static final String BASE_SELECT =
            "SELECT o.id, o.operator_id, o.target_user_id, o.operate_type, o.operate_time, o.remark, "
                    + "op.real_name AS operator_name, tu.username AS target_username "
                    + "FROM t_operate_log o "
                    + "LEFT JOIN t_user op ON o.operator_id = op.id "
                    + "LEFT JOIN t_user tu ON o.target_user_id = tu.id ";

    @Override
    public int insert(OperateLog log) {
        String sql = "INSERT INTO t_operate_log (operator_id, target_user_id, operate_type, operate_time, remark) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, log.getOperatorId());
            if (log.getTargetUserId() == null) {
                ps.setNull(2, java.sql.Types.INTEGER);
            } else {
                ps.setInt(2, log.getTargetUserId());
            }
            ps.setString(3, log.getOperateType());
            ps.setTimestamp(4, log.getOperateTime());
            ps.setString(5, log.getRemark());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("写入操作日志失败", e);
        }
    }

    @Override
    public List<OperateLog> findPage(String keyword, int startIndex, int pageSize) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1");
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND tu.username LIKE ?");
        }
        sql.append(" ORDER BY o.operate_time DESC, o.id DESC LIMIT ?, ?");

        List<OperateLog> logs = new ArrayList<OperateLog>();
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
            throw new RuntimeException("分页查询操作日志失败", e);
        }
        return logs;
    }

    @Override
    public int count(String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM t_operate_log o LEFT JOIN t_user tu ON o.target_user_id = tu.id WHERE 1 = 1");
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND tu.username LIKE ?");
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
            throw new RuntimeException("统计操作日志数量失败", e);
        }
    }

    private OperateLog map(ResultSet rs) throws SQLException {
        OperateLog log = new OperateLog();
        log.setId(rs.getInt("id"));
        log.setOperatorId(rs.getInt("operator_id"));
        int targetId = rs.getInt("target_user_id");
        log.setTargetUserId(rs.wasNull() ? null : targetId);
        log.setOperateType(rs.getString("operate_type"));
        log.setOperateTime(rs.getTimestamp("operate_time"));
        log.setRemark(rs.getString("remark"));
        log.setOperatorName(rs.getString("operator_name"));
        log.setTargetUsername(rs.getString("target_username"));
        return log;
    }
}
