package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 志愿条目 */
@Data
@TableName("volunteer_item")
public class VolunteerItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long planId;

    private Long collegeId;

    private Long majorId;

    private Integer sortNo;

    /** 冲 / 稳 / 保 */
    private String levelTag;

    private Integer checked;

    private String remark;

    // ---------- 以下为展示用非库字段 ----------
    @TableField(exist = false)
    private String collegeName;

    @TableField(exist = false)
    private String majorName;

    @TableField(exist = false)
    private String province;

    @TableField(exist = false)
    private String level;

    @TableField(exist = false)
    private String nature;

    /** 近三年最低分：2023,2024,2025 */
    @TableField(exist = false)
    private String scoreHistory;

    /** 近三年最低位次 */
    @TableField(exist = false)
    private String rankHistory;

    /** 最近一年最低分（用于概率估算） */
    @TableField(exist = false)
    private Integer lastMinScore;

    /** 最近一年最低位次 */
    @TableField(exist = false)
    private Integer lastMinRank;

    /** 录取概率估算 0-100 */
    @TableField(exist = false)
    private Integer probability;

    /** 宿舍简况 */
    @TableField(exist = false)
    private String dormBrief;
}
