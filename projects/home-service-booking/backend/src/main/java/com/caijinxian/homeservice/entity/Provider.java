package com.caijinxian.homeservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 服务人员。orderCount 为管理端列表统计的关联订单数，不落库。
 */
@Data
@TableName("provider")
public class Provider {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String phone;

    /** 逗号分隔的技能标签，如：保洁,深度保洁 */
    private String skillTags;

    /** 逗号分隔的服务区域，如：海珠区,番禺区 */
    private String serviceArea;

    private String avatar;

    private BigDecimal rating;

    private Integer completedCount;

    /** 1 可接单，0 停用 */
    private Integer available;

    @TableField(exist = false)
    private Integer orderCount;
}
