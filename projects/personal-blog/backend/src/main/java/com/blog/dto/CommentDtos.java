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
 * 评论相关 DTO。
 */
public final class CommentDtos {

    private CommentDtos() {
    }

    @Data
    public static class CommentRequest {
        @NotNull(message = "文章标识不能为空")
        private Long articleId;

        @NotBlank(message = "评论内容不能为空")
        @Size(max = 500, message = "评论内容不能超过 500 个字符")
        private String content;

        private Long parentId = 0L;
    }

    @Data
    public static class CommentVO {
        private Long commentId;
        private Long userId;
        private String nickname;
        private String avatar;
        private String content;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        private List<CommentVO> children = new ArrayList<>();
    }

    @Data
    public static class CommentAdminVO {
        private Long commentId;
        private Long articleId;
        private String articleTitle;
        private Long userId;
        private String nickname;
        private String content;
        private Integer status;
        private String ip;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
    }

    @Data
    public static class AuditRequest {
        @NotNull(message = "审核结果不能为空")
        private Integer status;
    }
}
