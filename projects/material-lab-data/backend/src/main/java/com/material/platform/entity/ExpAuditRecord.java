package com.material.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("exp_audit_record")
public class ExpAuditRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** PROJECT REPORT */
    private String targetType;
    private Long projectId;
    private Long reportId;
    private Long auditorId;
    /** APPROVE REJECT */
    private String auditResult;
    private String auditOpinion;
    private LocalDateTime auditTime;
}
