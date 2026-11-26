package com.bs.dao.impl;

import com.bs.dao.ArticleDao;
import com.bs.entity.Article;
import com.bs.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 文章数据访问实现。
 */
public class ArticleDaoImpl implements ArticleDao {

    /** 公共查询语句：同时取出类型名称、作者姓名和评论数量 */
    private static final String BASE_SELECT =
            "SELECT a.id, a.title, a.type_id, a.user_id, a.content, a.publish_date, a.last_modify_date, "
                    + "t.name AS type_name, u.real_name AS author_name, u.username AS author_username, "
                    + "(SELECT COUNT(*) FROM t_comment c WHERE c.article_id = a.id AND c.status = 1) AS comment_count "
                    + "FROM t_article a "
                    + "LEFT JOIN t_article_type t ON a.type_id = t.id "
                    + "LEFT JOIN t_user u ON a.user_id = u.id ";

    @Override
    public int insert(Article article) {
        String sql = "INSERT INTO t_article (title, type_id, user_id, content, publish_date, last_modify_date) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, article.getTitle());
            ps.setInt(2, article.getTypeId());
            ps.setInt(3, article.getUserId());
            ps.setString(4, article.getContent());
            ps.setTimestamp(5, article.getPublishDate());
            ps.setTimestamp(6, article.getLastModifyDate());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    article.setId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("新增文章失败", e);
        }
    }

    @Override
    public int update(Article article) {
        String sql = "UPDATE t_article SET title = ?, type_id = ?, content = ?, last_modify_date = ? "
                + "WHERE id = ? AND user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, article.getTitle());
            ps.setInt(2, article.getTypeId());
            ps.setString(3, article.getContent());
            ps.setTimestamp(4, article.getLastModifyDate());
            ps.setInt(5, article.getId());
            ps.setInt(6, article.getUserId());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改文章失败", e);
        }
    }

    @Override
    public int delete(int id) {
        String sql = "DELETE FROM t_article WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("删除文章失败", e);
        }
    }

    @Override
    public Article findById(int id) {
        String sql = BASE_SELECT + "WHERE a.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询文章详情失败", e);
        }
    }

    @Override
    public List<Article> findLatest(int limit) {
        String sql = BASE_SELECT + "ORDER BY a.publish_date DESC, a.id DESC LIMIT ?";
        List<Article> articles = new ArrayList<Article>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    articles.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询最新文章失败", e);
        }
        return articles;
    }

    @Override
    public List<Article> findPage(Integer userId, Integer typeId, String keyword, String publishDate,
                                  int startIndex, int pageSize) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        appendConditions(sql, params, userId, typeId, keyword, publishDate);
        sql.append(" ORDER BY a.publish_date DESC, a.id DESC LIMIT ?, ?");
        params.add(startIndex);
        params.add(pageSize);

        List<Article> articles = new ArrayList<Article>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    articles.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("分页查询文章失败", e);
        }
        return articles;
    }

    @Override
    public int count(Integer userId, Integer typeId, String keyword, String publishDate) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM t_article a WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        appendConditions(sql, params, userId, typeId, keyword, publishDate);
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计文章数量失败", e);
        }
    }

    @Override
    public int countByType(int typeId) {
        String sql = "SELECT COUNT(*) FROM t_article WHERE type_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, typeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计类型文章数量失败", e);
        }
    }

    @Override
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM t_article";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("统计文章总数失败", e);
        }
    }

    /** 拼接组合查询条件 */
    private void appendConditions(StringBuilder sql, List<Object> params, Integer userId, Integer typeId,
                                  String keyword, String publishDate) {
        if (userId != null) {
            sql.append(" AND a.user_id = ?");
            params.add(userId);
        }
        if (typeId != null) {
            sql.append(" AND a.type_id = ?");
            params.add(typeId);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND a.title LIKE ?");
            params.add("%" + keyword.trim() + "%");
        }
        if (publishDate != null && !publishDate.trim().isEmpty()) {
            sql.append(" AND DATE_FORMAT(a.publish_date, '%Y-%m-%d') = ?");
            params.add(publishDate.trim());
        }
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private Article map(ResultSet rs) throws SQLException {
        Article article = new Article();
        article.setId(rs.getInt("id"));
        article.setTitle(rs.getString("title"));
        article.setTypeId(rs.getInt("type_id"));
        article.setTypeName(rs.getString("type_name"));
        article.setUserId(rs.getInt("user_id"));
        article.setContent(rs.getString("content"));
        article.setPublishDate(rs.getTimestamp("publish_date"));
        article.setLastModifyDate(rs.getTimestamp("last_modify_date"));
        article.setAuthorName(rs.getString("author_name"));
        article.setAuthorUsername(rs.getString("author_username"));
        article.setCommentCount(rs.getInt("comment_count"));
        return article;
    }
}
