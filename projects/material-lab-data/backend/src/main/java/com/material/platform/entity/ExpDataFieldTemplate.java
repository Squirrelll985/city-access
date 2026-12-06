package com.material.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("exp_data_field_template")
public class ExpDataFieldTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long experimentTypeId;
    private String fieldName;
    private String fieldCode;
    private String fieldType;
    private String unit;
    private Integer isRequired;
    private Integer sortOrder;
}
