package com.bs.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 评论实体类，对应数据表 t_comment。
 * 通过 parentId 支持对评论的回复；通过 status 实现“禁用”而非物理删除。
 */
public class Comment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评论编号 */
    private Integer id;
    /** 所属文章编号 */
    private Integer articleId;
    /** 评论人编号 */
    private Integer userId;
    /** 评论人登录名（关联查询获得） */
    private String username;
    /** 评论人姓名（关联查询获得） */
    private String realName;
    /** 评论人头像（关联查询获得） */
    private String avatar;
    /** 评论内容 */
    private String content;
    /** 父评论编号，0 表示直接评论文章 */
    private Integer parentId;
    /** 被回复人姓名（关联查询获得） */
    private String replyToName;
    /** 状态：1 正常，0 已禁用 */
    private Integer status;
    /** 评论时间 */
    private Timestamp createDate;

    /** 非持久化属性：文章标题，用于后台评论列表 */
    private String articleTitle;

    public Comment() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getArticleId() {
        return articleId;
    }

    public void setArticleId(Integer articleId) {
        this.articleId = articleId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getParentId() {
        return parentId;
    }

    public void setParentId(Integer parentId) {
        this.parentId = parentId;
    }

    public String getReplyToName() {
        return replyToName;
    }

    public void setReplyToName(String replyToName) {
        this.replyToName = replyToName;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Timestamp getCreateDate() {
        return createDate;
    }

    public void setCreateDate(Timestamp createDate) {
        this.createDate = createDate;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public void setArticleTitle(String articleTitle) {
        this.articleTitle = articleTitle;
    }

    public boolean isReply() {
        return parentId != null && parentId > 0;
    }
}
