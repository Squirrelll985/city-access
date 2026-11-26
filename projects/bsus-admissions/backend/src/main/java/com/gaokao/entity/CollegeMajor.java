package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 院校专业开设 */
@Data
@TableName("college_major")
public class CollegeMajor {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long collegeId;

    private Long majorId;

    private Integer year;

    private String duration;

    private Integer tuition;

    private Integer planCount;

    private Integer isNew;

    private Integer isStopped;

    private LocalDateTime createdAt;

    // ---------- 展示用 ----------
    @TableField(exist = false)
    private String majorName;

    @TableField(exist = false)
    private String category;

    @TableField(exist = false)
    private String subjectRequire;

    @TableField(exist = false)
    private String degree;

    @TableField(exist = false)
    private String intro;
}
