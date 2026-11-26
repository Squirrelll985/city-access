package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 招生计划 */
@Data
@TableName("enrollment_plan")
public class EnrollmentPlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long collegeId;

    private Long majorId;

    private String province;

    private Integer year;

    private String subjectGroup;

    private Integer planNum;

    private Integer tuition;

    private LocalDateTime createdAt;
}
