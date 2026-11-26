package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 专业库（对应库表 major）
 */
@Data
@TableName("major")
public class Major {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 专业代码 */
    private String majorCode;

    @NotBlank(message = "专业名称不能为空")
    private String name;

    /** 学科门类：工学 / 理学 / 医学 … */
    private String category;

    /** 专业大类：计算机类 / 电子信息类 … */
    private String majorClass;

    /** 选科要求 */
    private String subjectRequire;

    /** 学制 */
    private String duration;

    /** 授予学位 */
    private String degree;

    private String intro;

    private LocalDateTime createdAt;
}
