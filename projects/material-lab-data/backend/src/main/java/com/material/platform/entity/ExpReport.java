package com.material.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("exp_report")
public class ExpReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String reportNo;
    private Long projectId;
    private String title;
    private String content;
    private String fileUrl;
    /** DRAFT PENDING_AUDIT APPROVED REJECTED */
    private String status;
    private Long submitterId;
    private LocalDateTime submitTime;
    private String auditOpinion;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
