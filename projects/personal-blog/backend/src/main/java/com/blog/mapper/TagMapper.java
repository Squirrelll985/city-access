package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.Tag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {

    /**
     * 统计各标签下已发布文章数量。
     */
    @Select("SELECT at.tag_id AS tagId, COUNT(*) AS total FROM t_article_tag at "
            + "JOIN t_article a ON a.article_id = at.article_id "
            + "WHERE a.is_deleted = 0 AND a.status = 2 GROUP BY at.tag_id")
    List<Map<String, Object>> countPublishedByTag();
}
