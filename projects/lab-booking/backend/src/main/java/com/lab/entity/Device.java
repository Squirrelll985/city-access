package com.lab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备表 device
 */
@Data
@TableName("device")
public class Device {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 设备编号（唯一） */
    private String code;

    /** 设备名称 */
    private String name;

    /** 分类 ID */
    private Long categoryId;

    /** 存放地点 */
    private String location;

    /** 设备图片地址 */
    private String image;

    /** 设备说明 */
    private String description;

    /** 状态：AVAILABLE 可预约 / MAINTENANCE 维修中 / DISABLED 停用 */
    private String status;

    /** 是否需要审批：1 是 0 否 */
    private Integer needApprove;

    /** 单次最长预约时长（小时） */
    private Integer maxHours;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime updateTime;
}
