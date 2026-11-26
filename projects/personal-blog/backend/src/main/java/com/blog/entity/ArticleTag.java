package com.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文章标签关联。
 */
@Data
@TableName("t_article_tag")
public class ArticleTag {

    private Long articleId;

    private Long tagId;

    private LocalDateTime createTime;
}
