package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

/** 报考政策 */
@Data
@TableName("policy")
public class Policy {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String province;

    private Integer year;

    @NotBlank(message = "标题不能为空")
    private String title;

    private String content;

    private String category;

    private LocalDateTime publishTime;

    private Integer status;
}
