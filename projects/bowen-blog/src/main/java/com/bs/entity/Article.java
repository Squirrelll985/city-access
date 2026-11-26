package com.bs.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 文章实体类，对应数据表 t_article。
 */
public class Article implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文章编号 */
    private Integer id;
    /** 文章标题 */
    private String title;
    /** 文章类型编号 */
    private Integer typeId;
    /** 文章类型名称（关联查询获得） */
    private String typeName;
    /** 作者编号 */
    private Integer userId;
    /** 作者姓名（关联查询获得） */
    private String authorName;
    /** 作者登录名（关联查询获得） */
    private String authorUsername;
    /** 文章内容，支持富文本 HTML */
    private String content;
    /** 发表日期 */
    private Timestamp publishDate;
    /** 最后修改日期 */
    private Timestamp lastModifyDate;

    /** 非持久化属性：已启用的评论数量 */
    private int commentCount;

    public Article() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getTypeId() {
        return typeId;
    }

    public void setTypeId(Integer typeId) {
        this.typeId = typeId;
    }

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public void setAuthorUsername(String authorUsername) {
        this.authorUsername = authorUsername;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Timestamp getPublishDate() {
        return publishDate;
    }

    public void setPublishDate(Timestamp publishDate) {
        this.publishDate = publishDate;
    }

    public Timestamp getLastModifyDate() {
        return lastModifyDate;
    }

    public void setLastModifyDate(Timestamp lastModifyDate) {
        this.lastModifyDate = lastModifyDate;
    }

    public int getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(int commentCount) {
        this.commentCount = commentCount;
    }
}
