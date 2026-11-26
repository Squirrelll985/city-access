package com.bs.dao.impl;

import com.bs.dao.CommentDao;
import com.bs.entity.Comment;
import com.bs.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 评论数据访问实现。
 */
public class CommentDaoImpl implements CommentDao {

    @Override
    public int insert(Comment comment) {
        String sql = "INSERT INTO t_comment (article_id, user_id, content, parent_id, status, create_date) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, comment.getArticleId());
            ps.setInt(2, comment.getUserId());
            ps.setString(3, comment.getContent());
            ps.setInt(4, comment.getParentId() == null ? 0 : comment.getParentId());
            ps.setInt(5, comment.getStatus() == null ? 1 : comment.getStatus());
            ps.setTimestamp(6, comment.getCreateDate());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    comment.setId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("发表评论失败", e);
        }
    }

    @Override
    public Comment findById(int id) {
        String sql = "SELECT c.id, c.article_id, c.user_id, c.content, c.parent_id, c.status, c.create_date, "
                + "u.username, u.real_name, u.avatar "
                + "FROM t_comment c JOIN t_user u ON c.user_id = u.id WHERE c.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Comment comment = new Comment();
                    comment.setId(rs.getInt("id"));
                    comment.setArticleId(rs.getInt("article_id"));
                    comment.setUserId(rs.getInt("user_id"));
                    comment.setContent(rs.getString("content"));
                    comment.setParentId(rs.getInt("parent_id"));
                    comment.setStatus(rs.getInt("status"));
                    comment.setCreateDate(rs.getTimestamp("create_date"));
                    comment.setUsername(rs.getString("username"));
                    comment.setRealName(rs.getString("real_name"));
                    comment.setAvatar(rs.getString("avatar"));
                    return comment;
                }
                return null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询评论失败", e);
        }
    }

    @Override
    public List<Comment> findByArticle(int articleId, boolean includeDisabled) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.id, c.article_id, c.user_id, c.content, c.parent_id, c.status, c.create_date, "
                        + "u.username, u.real_name, u.avatar, pu.real_name AS reply_name "
                        + "FROM t_comment c "
                        + "JOIN t_user u ON c.user_id = u.id "
                        + "LEFT JOIN t_comment pc ON c.parent_id = pc.id "
                        + "LEFT JOIN t_user pu ON pc.user_id = pu.id "
                        + "WHERE c.article_id = ?");
        if (!includeDisabled) {
            sql.append(" AND c.status = 1");
        }
        sql.append(" ORDER BY c.create_date ASC, c.id ASC");

        List<Comment> comments = new ArrayList<Comment>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, articleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    comments.add(mapArticleComment(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询文章评论失败", e);
        }
        return comments;
    }

    @Override
    public List<Comment> findPage(Integer status, int startIndex, int pageSize) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.id, c.article_id, c.user_id, c.content, c.parent_id, c.status, c.create_date, "
                        + "u.username, u.real_name, u.avatar, a.title AS article_title, pu.real_name AS reply_name "
                        + "FROM t_comment c "
                        + "JOIN t_user u ON c.user_id = u.id "
                        + "JOIN t_article a ON c.article_id = a.id "
                        + "LEFT JOIN t_comment pc ON c.parent_id = pc.id "
                        + "LEFT JOIN t_user pu ON pc.user_id = pu.id "
                        + "WHERE 1 = 1");
        if (status != null) {
            sql.append(" AND c.status = ?");
        }
        sql.append(" ORDER BY c.create_date DESC, c.id DESC LIMIT ?, ?");

        List<Comment> comments = new ArrayList<Comment>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            if (status != null) {
                ps.setInt(index++, status);
            }
            ps.setInt(index++, startIndex);
            ps.setInt(index, pageSize);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Comment comment = mapArticleComment(rs);
                    comment.setArticleTitle(rs.getString("article_title"));
                    comments.add(comment);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("分页查询评论失败", e);
        }
        return comments;
    }

    @Override
    public int count(Integer status) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM t_comment WHERE 1 = 1");
        if (status != null) {
            sql.append(" AND status = ?");
        }
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (status != null) {
                ps.setInt(1, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计评论数量失败", e);
        }
    }

    @Override
    public int updateStatus(int id, int status) {
        String sql = "UPDATE t_comment SET status = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改评论状态失败", e);
        }
    }

    @Override
    public int countByArticle(int articleId) {
        String sql = "SELECT COUNT(*) FROM t_comment WHERE article_id = ? AND status = 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, articleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计文章评论数量失败", e);
        }
    }

    private Comment mapArticleComment(ResultSet rs) throws SQLException {
        Comment comment = new Comment();
        comment.setId(rs.getInt("id"));
        comment.setArticleId(rs.getInt("article_id"));
        comment.setUserId(rs.getInt("user_id"));
        comment.setContent(rs.getString("content"));
        comment.setParentId(rs.getInt("parent_id"));
        comment.setStatus(rs.getInt("status"));
        comment.setCreateDate(rs.getTimestamp("create_date"));
        comment.setUsername(rs.getString("username"));
        comment.setRealName(rs.getString("real_name"));
        comment.setAvatar(rs.getString("avatar"));
        comment.setReplyToName(rs.getString("reply_name"));
        return comment;
    }
}
