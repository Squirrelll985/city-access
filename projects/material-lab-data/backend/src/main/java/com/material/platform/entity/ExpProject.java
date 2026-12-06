package com.material.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("exp_project")
public class ExpProject {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String projectNo;
    private String projectName;
    private Long experimentTypeId;
    private Long creatorId;
    private String description;
    /** DRAFT PENDING_AUDIT APPROVED REJECTED ARCHIVED */
    private String status;
    private LocalDateTime submitTime;
    private Integer archiveFlag;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
