package com.bs.dao;

import com.bs.entity.Article;

import java.util.List;

/**
 * 文章数据访问接口。
 */
public interface ArticleDao {

    /** 新增文章，返回自增主键 */
    int insert(Article article);

    /** 修改文章标题、类型、内容 */
    int update(Article article);

    /** 删除文章 */
    int delete(int id);

    /** 按主键查询文章（含类型名、作者名、评论数） */
    Article findById(int id);

    /** 查询最新发表的文章 */
    List<Article> findLatest(int limit);

    /**
     * 组合条件分页查询。
     *
     * @param userId      作者编号，可为空
     * @param typeId      类型编号，可为空
     * @param keyword     标题关键字，可为空
     * @param publishDate 发表日期 yyyy-MM-dd，可为空
     */
    List<Article> findPage(Integer userId, Integer typeId, String keyword, String publishDate,
                           int startIndex, int pageSize);

    /** 组合条件统计总数，参数含义同 findPage */
    int count(Integer userId, Integer typeId, String keyword, String publishDate);

    /** 统计某类型下的文章数量 */
    int countByType(int typeId);

    /** 全部文章数量 */
    int countAll();
}
