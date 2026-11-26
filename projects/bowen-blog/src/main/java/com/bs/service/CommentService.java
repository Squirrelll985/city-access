package com.bs.service;

import com.bs.entity.Comment;
import com.bs.entity.User;
import com.bs.util.PageBean;

import java.util.List;

/**
 * 评论业务接口。
 */
public interface CommentService {

    /** 发表评论或回复评论 */
    void add(Comment comment, User user);

    /** 查询文章下的评论，管理员视图包含已禁用评论 */
    List<Comment> listByArticle(int articleId, boolean includeDisabled);

    /** 管理员分页查询评论 */
    PageBean<Comment> adminPage(Integer status, int pageNo, int pageSize);

    /** 禁用或启用评论 */
    void changeStatus(int commentId, int status);

    /** 文章正常评论数量 */
    int countByArticle(int articleId);
}
