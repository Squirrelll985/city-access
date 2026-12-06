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
public class MarketingActivity {
    private Long id;
    private String title;
    private String platform;
    /** PRESALE / COUPON / FLASH_SALE / OTHER */
    private String activityType;
    private String description;
    private String linkUrl;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer heatScore;
    private Long creatorId;
    private Integer status;
    private LocalDateTime createdAt;
}
