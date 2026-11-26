package com.bs.dao.impl;

import com.bs.dao.ArticleTypeDao;
import com.bs.entity.ArticleType;
import com.bs.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 文章类型数据访问实现。
 */
public class ArticleTypeDaoImpl implements ArticleTypeDao {

    private static final String BASE_SELECT =
            "SELECT t.id, t.name, t.user_id, t.create_date, "
                    + "(SELECT COUNT(*) FROM t_article a WHERE a.type_id = t.id) AS article_count "
                    + "FROM t_article_type t ";

    @Override
    public List<ArticleType> findByUserId(int userId) {
        String sql = BASE_SELECT + "WHERE t.user_id = ? ORDER BY t.id ASC";
        List<ArticleType> types = new ArrayList<ArticleType>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    types.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询文章类型失败", e);
        }
        return types;
    }

    @Override
    public ArticleType findById(int id) {
        String sql = BASE_SELECT + "WHERE t.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询文章类型失败", e);
        }
    }

    @Override
    public ArticleType findByUserIdAndName(int userId, String name) {
        String sql = BASE_SELECT + "WHERE t.user_id = ? AND t.name = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询文章类型失败", e);
        }
    }

    @Override
    public int insert(ArticleType type) {
        String sql = "INSERT INTO t_article_type (name, user_id, create_date) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, type.getName());
            ps.setInt(2, type.getUserId());
            ps.setTimestamp(3, type.getCreateDate());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    type.setId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("新增文章类型失败", e);
        }
    }

    @Override
    public int update(ArticleType type) {
        String sql = "UPDATE t_article_type SET name = ? WHERE id = ? AND user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type.getName());
            ps.setInt(2, type.getId());
            ps.setInt(3, type.getUserId());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改文章类型失败", e);
        }
    }

    @Override
    public int delete(int id) {
        String sql = "DELETE FROM t_article_type WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("删除文章类型失败", e);
        }
    }

    @Override
    public int countByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM t_article_type WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计文章类型数量失败", e);
        }
    }

    private ArticleType map(ResultSet rs) throws SQLException {
        ArticleType type = new ArticleType();
        type.setId(rs.getInt("id"));
        type.setName(rs.getString("name"));
        type.setUserId(rs.getInt("user_id"));
        type.setCreateDate(rs.getTimestamp("create_date"));
        type.setArticleCount(rs.getInt("article_count"));
        return type;
    }
}
