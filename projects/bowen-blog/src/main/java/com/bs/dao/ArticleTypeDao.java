package com.bs.dao;

import com.bs.entity.ArticleType;

import java.util.List;

/**
 * 文章类型数据访问接口。
 */
public interface ArticleTypeDao {

    /** 查询某用户的全部类型，并统计类型下文章数量 */
    List<ArticleType> findByUserId(int userId);

    /** 按主键查询 */
    ArticleType findById(int id);

    /** 按用户与名称查询，用于重名校验 */
    ArticleType findByUserIdAndName(int userId, String name);

    /** 新增类型 */
    int insert(ArticleType type);

    /** 修改类型名称 */
    int update(ArticleType type);

    /** 删除类型 */
    int delete(int id);

    /** 统计某用户的类型数量 */
    int countByUserId(int userId);
}
