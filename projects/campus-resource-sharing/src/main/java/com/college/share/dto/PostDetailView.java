package com.college.share.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PostDetailView {
    private Long id;
    private Long userId;
    private String authorNickname;
    private Long activityId;
    private String title;
    private String content;
    private String tags;
    private Integer viewCount;
    private Integer likeCount;
    private LocalDateTime createdAt;
    private Boolean likedByMe;
}
