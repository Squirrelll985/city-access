package com.blog.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 文章相关 DTO。
 */
public final class ArticleDtos {

    private ArticleDtos() {
    }

    @Data
    public static class ArticleRequest {
        @NotBlank(message = "标题不能为空")
        @Size(max = 200, message = "标题长度不能超过 200 个字符")
        private String title;

        @Size(max = 500, message = "摘要长度不能超过 500 个字符")
        private String summary;

        @NotBlank(message = "正文不能为空")
        private String content;

        private String coverImage;

        @NotNull(message = "请选择分类")
        private Long categoryId;

        private List<Long> tagIds = new ArrayList<>();

        /** 0 草稿，2 已发布 */
        private Integer status = 0;

        private Integer isTop = 0;
    }

    @Data
    public static class ArticleListVO {
        private Long articleId;
        private String title;
        private String summary;
        private String coverImage;
        private Long categoryId;
        private String categoryName;
        private Long authorId;
        private String authorName;
        private List<String> tags = new ArrayList<>();
        private Integer viewCount;
        private Integer likeCount;
        private Integer commentCount;
        private Integer isTop;
        private Integer status;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime publishTime;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
    }

    @Data
    public static class ArticleDetailVO extends ArticleListVO {
        private String content;
        private ArticleBrief prev;
        private ArticleBrief next;
    }

    @Data
    public static class ArticleBrief {
        private Long articleId;
        private String title;

        public ArticleBrief() {
        }

        public ArticleBrief(Long articleId, String title) {
            this.articleId = articleId;
            this.title = title;
        }
    }

    @Data
    public static class HotArticleVO {
        private Long articleId;
        private String title;
        private Integer viewCount;
    }

    @Data
    public static class ArchiveItem {
        private Integer year;
        private Integer month;
        private Long count;
    }
}
