package com.smv.sales.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 会员等级配置
 */
@Data
@TableName("member_level")
public class MemberLevel {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String levelName;

    private Integer minPoints;

    private Integer maxPoints;

    private BigDecimal discount;

    private String remark;
}
