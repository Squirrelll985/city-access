package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 志愿方案 */
@Data
@TableName("volunteer_plan")
public class VolunteerPlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String name;

    private String province;

    private Integer score;

    private Integer rankNo;

    private String subjects;

    private String levelPref;

    private String majorPref;

    private String cityPref;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 非数据库字段：条目数 */
    @TableField(exist = false)
    private Integer itemCount;
}
