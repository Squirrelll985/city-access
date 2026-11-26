package com.lab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 耗材表 consumable
 */
@Data
@TableName("consumable")
public class Consumable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 耗材名称 */
    private String name;

    /** 规格型号 */
    private String spec;

    /** 计量单位 */
    private String unit;

    /** 库存数量 */
    private Integer stock;

    /** 库存预警值 */
    private Integer warnStock;

    /** 图片 */
    private String image;

    /** 备注 */
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime updateTime;
}
