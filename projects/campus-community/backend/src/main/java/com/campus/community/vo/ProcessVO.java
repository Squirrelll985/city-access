package com.campus.community.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ProcessVO {
    private Long id;
    private String action;
    private String description;
    private String operatorName;
    private LocalDateTime createTime;
}
