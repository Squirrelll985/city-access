package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 院校表（对应库表 college）
 */
@Data
@TableName("college")
public class University {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 院校代码 */
    private String collegeCode;

    @NotBlank(message = "院校名称不能为空")
    private String name;

    private String province;

    private String city;

    /** 层次：本科 / 专科 */
    private String level;

    /** 办学性质：公办 / 民办 / 中外合作 */
    private String nature;

    @TableField("is_985")
    private Integer is985;

    @TableField("is_211")
    private Integer is211;

    private Integer isDoubleFirst;

    private Long typeId;

    /** 院校类型：综合 / 理工 / 师范 … */
    private String type;

    private Integer foundedYear;

    private String website;

    private String intro;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
