package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户答题记录 */
@Data
@TableName("assessment_answer")
public class AssessmentAnswer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long resultId;

    private Long userId;

    private Integer questionNo;

    private String optionCode;

    private Integer score;

    private LocalDateTime createdAt;
}
