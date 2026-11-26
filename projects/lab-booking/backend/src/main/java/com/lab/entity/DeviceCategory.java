package com.lab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备分类表 device_category
 */
@Data
@TableName("device_category")
public class DeviceCategory {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 分类名称（唯一） */
    private String name;

    /** 排序号，升序展示 */
    private Integer sort;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createTime;
}
