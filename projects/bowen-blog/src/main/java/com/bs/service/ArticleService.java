package com.bs.service;

import com.bs.entity.Article;
import com.bs.entity.User;
import com.bs.util.PageBean;

import java.util.List;

/**
 * 文章业务接口。
 */
public interface ArticleService {

    /** 发表文章 */
    Article publish(Article article, User author);

    /** 修改文章 */
    void update(Article article, User author);

    /** 删除文章 */
    void delete(int articleId, User author);

    /** 查询文章详情 */
    Article findById(int articleId);

    /** 最新文章列表 */
    List<Article> latest(int limit);

    /** 组合条件分页查询 */
    PageBean<Article> findPage(Integer userId, Integer typeId, String keyword, String publishDate,
                               int pageNo, int pageSize);

    /** 全部文章数量 */
    int countAll();
}
