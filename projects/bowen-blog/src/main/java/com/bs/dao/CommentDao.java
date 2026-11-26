package com.bs.dao;

import com.bs.entity.Comment;

import java.util.List;

/**
 * 评论数据访问接口。
 */
public interface CommentDao {

    /** 新增评论 */
    int insert(Comment comment);

    /** 按主键查询评论 */
    Comment findById(int id);

    /** 查询某文章下的评论，includeDisabled 为 true 时包含已禁用评论（管理员视图） */
    List<Comment> findByArticle(int articleId, boolean includeDisabled);

    /** 后台分页查询全部评论，status 为空表示全部 */
    List<Comment> findPage(Integer status, int startIndex, int pageSize);

    /** 后台统计评论数量 */
    int count(Integer status);

    /** 修改评论状态：1 正常，0 禁用 */
    int updateStatus(int id, int status);

    /** 统计某篇文章中正常状态的评论数 */
    int countByArticle(int articleId);
}
