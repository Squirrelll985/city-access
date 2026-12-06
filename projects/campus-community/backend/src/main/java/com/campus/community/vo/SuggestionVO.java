package com.campus.community.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class SuggestionVO {
    private Long id;
    private Long userId;
    private String userName;
    private String category;
    private String title;
    private String content;
    private String priority;
    private String status;
    private String auditResult;
    private String auditRemark;
    private Long auditorId;
    private String auditorName;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<ProcessVO> processes;
}
