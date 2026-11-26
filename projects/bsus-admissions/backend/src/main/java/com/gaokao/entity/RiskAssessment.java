package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 志愿风险评估 */
@Data
@TableName("risk_assessment")
public class RiskAssessment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long planId;

    private Integer rushCount;

    private Integer stableCount;

    private Integer safeCount;

    private String riskLevel;

    private String riskText;

    private LocalDateTime createdAt;
}
