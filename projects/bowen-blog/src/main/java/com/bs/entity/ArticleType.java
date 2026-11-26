package com.bs.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 文章类型实体类，对应数据表 t_article_type。
 * 类型按用户隔离，每个用户只能管理和使用自己创建的类型。
 */
public class ArticleType implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 类型编号 */
    private Integer id;
    /** 类型名称 */
    private String name;
    /** 所属用户编号 */
    private Integer userId;
    /** 创建日期 */
    private Timestamp createDate;

    /** 非持久化属性：该类型下的文章数量 */
    private int articleCount;

    public ArticleType() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Timestamp getCreateDate() {
        return createDate;
    }

    public void setCreateDate(Timestamp createDate) {
        this.createDate = createDate;
    }

    public int getArticleCount() {
        return articleCount;
    }

    public void setArticleCount(int articleCount) {
        this.articleCount = articleCount;
    }
}
