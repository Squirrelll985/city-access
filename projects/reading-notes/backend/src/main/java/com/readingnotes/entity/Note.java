package com.readingnotes.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Note {
    private Long id;
    private Long userId;
    private String title;
    private String bookName;
    private String bookAuthor;
    private String category;
    private String cover;
    private String summary;
    private String content;
    private Integer rating;
    private Boolean isPublic;
    private String tags;
    private Integer viewCount;
    private Integer likeCount;
    private Integer favoriteCount;
    private Integer commentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 关联查询字段：作者昵称、头像 */
    private String authorName;
    private String authorAvatar;

    /** 当前登录用户是否已点赞 / 收藏 */
    private Boolean liked;
    private Boolean favorited;
}
