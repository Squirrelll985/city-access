package com.college.share.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SharePost {
    private Long id;
    private Long userId;
    private Long activityId;
    private String title;
    private String content;
    private String tags;
    private Integer viewCount;
    private Integer likeCount;
    private LocalDateTime createdAt;
}
