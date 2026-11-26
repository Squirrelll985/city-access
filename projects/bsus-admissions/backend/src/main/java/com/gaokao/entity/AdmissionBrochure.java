package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 招生简章 */
@Data
@TableName("admission_brochure")
public class AdmissionBrochure {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long collegeId;

    private Integer year;

    private String title;

    private String fileUrl;

    private String summary;

    private LocalDateTime createdAt;
}
