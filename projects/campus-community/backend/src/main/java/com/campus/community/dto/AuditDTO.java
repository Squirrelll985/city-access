package com.campus.community.dto;

import lombok.Data;

@Data
public class AuditDTO {
    private String status;
    private String auditResult;
    private String auditRemark;
}
