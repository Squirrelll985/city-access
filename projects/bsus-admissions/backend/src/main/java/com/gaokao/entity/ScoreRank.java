package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 一分一段表
 */
@Data
@TableName("score_rank")
public class ScoreRank {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer year;

    private String province;

    private String subjectGroup;

    private Integer score;

    private Integer personCount;

    private Integer cumulative;
}
