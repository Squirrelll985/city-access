package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.ArticleTag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文章标签关联。复合主键，仅使用自定义的新增/删除语句与条件查询。
 */
@Mapper
public interface ArticleTagMapper extends BaseMapper<ArticleTag> {

    @Select("SELECT tag_id FROM t_article_tag WHERE article_id = #{articleId}")
    List<Long> selectTagIds(@Param("articleId") Long articleId);

    @Insert("INSERT INTO t_article_tag(article_id, tag_id, create_time) "
            + "VALUES(#{articleId}, #{tagId}, NOW())")
    int insertOne(@Param("articleId") Long articleId, @Param("tagId") Long tagId);

    @Delete("DELETE FROM t_article_tag WHERE article_id = #{articleId}")
    int deleteByArticleId(@Param("articleId") Long articleId);

    @Delete("DELETE FROM t_article_tag WHERE tag_id = #{tagId}")
    int deleteByTagId(@Param("tagId") Long tagId);

    @Select("SELECT COUNT(*) FROM t_article_tag at JOIN t_article a ON a.article_id = at.article_id "
            + "WHERE a.is_deleted = 0 AND at.tag_id = #{tagId}")
    long countArticlesByTag(@Param("tagId") Long tagId);

    @Select("SELECT DISTINCT article_id FROM t_article_tag WHERE tag_id = #{tagId}")
    List<Long> selectArticleIdsByTag(@Param("tagId") Long tagId);
}
