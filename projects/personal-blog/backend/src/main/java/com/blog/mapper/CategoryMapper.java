package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    /**
     * 统计各分类下已发布文章数量。
     */
    @Select("SELECT category_id AS categoryId, COUNT(*) AS total FROM t_article "
            + "WHERE is_deleted = 0 AND status = 2 GROUP BY category_id")
    List<Map<String, Object>> countPublishedByCategory();
}
