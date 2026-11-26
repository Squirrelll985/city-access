package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 历年分数线表
 */
@Data
@TableName("admission_score")
public class AdmissionScore {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotNull(message = "院校不能为空")
    @TableField("college_id")
    private Long universityId;

    /** 为空表示院校投档线 */
    private Long majorId;

    @NotNull(message = "年份不能为空")
    private Integer year;

    @NotNull(message = "省份不能为空")
    private String province;

    private String batch;

    private String subjectGroup;

    private Integer minScore;

    private Integer avgScore;

    private Integer minRank;

    private Integer planNum;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String universityName;

    @TableField(exist = false)
    private String majorName;
}
