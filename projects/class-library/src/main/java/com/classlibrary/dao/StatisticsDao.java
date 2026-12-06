package com.classlibrary.dao;

import com.classlibrary.model.RankItem;
import com.classlibrary.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计分析数据访问层
 */
public class StatisticsDao {

    /**
     * 最受欢迎图书 TOP5
     */
    public List<RankItem> getTopBooks() throws SQLException {
        String sql = "SELECT b.book_name, COUNT(r.id) AS borrow_count " +
                "FROM borrow_records r " +
                "JOIN books b ON r.book_id = b.id " +
                "GROUP BY b.id, b.book_name " +
                "ORDER BY borrow_count DESC " +
                "LIMIT 5";
        return queryRankList(sql, "book_name", "borrow_count");
    }

    /**
     * 学生借阅排行榜 TOP5
     */
    public List<RankItem> getTopStudents() throws SQLException {
        String sql = "SELECT s.name, COUNT(r.id) AS borrow_count " +
                "FROM borrow_records r " +
                "JOIN students s ON r.student_id = s.id " +
                "GROUP BY s.id, s.name " +
                "ORDER BY borrow_count DESC " +
                "LIMIT 5";
        return queryRankList(sql, "name", "borrow_count");
    }

    /**
     * 按状态统计借阅记录数量
     */
    public Map<String, Integer> getStatusCounts() throws SQLException {
        String sql = "SELECT status, COUNT(*) AS count FROM borrow_records GROUP BY status";
        Map<String, Integer> result = new HashMap<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                result.put(rs.getString("status"), rs.getInt("count"));
            }
            return result;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    private List<RankItem> queryRankList(String sql, String nameColumn, String countColumn) throws SQLException {
        List<RankItem> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new RankItem(rs.getString(nameColumn), rs.getInt(countColumn)));
            }
            return list;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }
}
