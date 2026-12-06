package com.college.share.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ActivitySaveRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题最长 200 字")
    private String title;
    @NotBlank(message = "平台不能为空")
    @Size(max = 100, message = "平台名称过长")
    private String platform;
    @NotBlank(message = "活动类型不能为空")
    @Pattern(regexp = "PRESALE|COUPON|FLASH_SALE|OTHER", message = "活动类型须为 PRESALE/COUPON/FLASH_SALE/OTHER")
    private String activityType;
    @Size(max = 8000, message = "描述过长")
    private String description;
    @Size(max = 512, message = "链接过长")
    private String linkUrl;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
