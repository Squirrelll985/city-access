package com.lab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 设备预约表 reservation
 */
@Data
@TableName("reservation")
public class Reservation {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约单号：R + yyyyMMdd + 4 位序号 */
    private String orderNo;

    /** 预约人 ID */
    private Long userId;

    /** 设备 ID */
    private Long deviceId;

    /** 预约日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reserveDate;

    /** 开始时间 */
    @JsonFormat(pattern = "HH:mm")
    private LocalTime startTime;

    /** 结束时间 */
    @JsonFormat(pattern = "HH:mm")
    private LocalTime endTime;

    /** 用途说明 */
    private String purpose;

    /** 附件 / 图片 */
    private String attachment;

    /** 状态：PENDING / APPROVED / REJECTED / CANCELLED / USING / RETURNED / OVERDUE */
    private String status;

    /** 驳回 / 取消原因 */
    private String rejectReason;

    /** 审批人 ID */
    private Long approveBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime approveTime;

    /** 签到时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime checkinTime;

    /** 归还时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime returnTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime updateTime;
}
