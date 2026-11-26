package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 测评结果 */
@Data
@TableName("assessment_result")
public class AssessmentResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 类型编码，如 I-N-F-J */
    private String typeCode;

    /** 类型名称，如 内倾·直觉·情感·判断 */
    private String typeName;

    private String traitSummary;

    private String prefSummary;

    private String majorSuggest;

    /** 各维度得分，形如 EI:3,SN:-2 */
    private String dimScores;

    private LocalDateTime createdAt;
}
