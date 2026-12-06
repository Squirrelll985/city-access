package com.campus.community.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PostVO {
    private Long id;
    private Long userId;
    private String authorName;
    private String authorAvatar;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String content;
    private String summary;
    private String coverImage;
    private String tags;
    private Integer viewCount;
    private Integer likeCount;
    private Integer commentCount;
    private Integer favoriteCount;
    private Integer isTop;
    private Integer isHidden;
    private Integer status;
    private Boolean liked;
    private Boolean favorited;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
