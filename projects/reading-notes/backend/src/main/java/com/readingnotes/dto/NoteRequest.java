package com.readingnotes.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank(message = "标题不能为空")
        @Size(max = 100, message = "标题最多 100 个字符")
        String title,

        @NotBlank(message = "书名不能为空")
        @Size(max = 100, message = "书名最多 100 个字符")
        String bookName,

        @Size(max = 64, message = "作者名最多 64 个字符")
        String bookAuthor,

        @Size(max = 20, message = "分类最多 20 个字符")
        String category,

        @Size(max = 500, message = "封面地址过长")
        String cover,

        @Size(max = 300, message = "摘要最多 300 个字符")
        String summary,

        @NotBlank(message = "笔记正文不能为空")
        @Size(max = 20000, message = "正文最多 20000 个字符")
        String content,

        @Min(value = 0, message = "评分不能小于 0")
        @Max(value = 5, message = "评分不能大于 5")
        Integer rating,

        Boolean isPublic,

        @Size(max = 100, message = "标签最多 100 个字符")
        String tags
) {
}
