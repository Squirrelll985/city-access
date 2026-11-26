package com.lab.vo;

import lombok.Data;

/**
 * 预约列表/详情返回对象，携带设备、预约人等冗余字段
 * <p>startTime / endTime 统一返回 HH:mm 字符串，避免前端再做截取；
 * 日期与日期时间在 SQL 中已用 DATE_FORMAT 转成约定格式的字符串。</p>
 */
@Data
public class ReservationVO {

    private Long id;

    private String orderNo;

    private Long userId;

    /** 预约人姓名 */
    private String userName;

    /** 预约人学号 / 工号 */
    private String userNo;

    private Long deviceId;

    /** 设备名称 */
    private String deviceName;

    /** 设备编号 */
    private String deviceCode;

    /** 设备存放地点 */
    private String location;

    /** 预约日期 yyyy-MM-dd */
    private String reserveDate;

    /** 开始时间，格式 HH:mm */
    private String startTime;

    /** 结束时间，格式 HH:mm */
    private String endTime;

    private String purpose;

    private String attachment;

    private String status;

    private String rejectReason;

    /** 审批时间 yyyy-MM-dd HH:mm:ss */
    private String approveTime;

    /** 签到时间 yyyy-MM-dd HH:mm:ss */
    private String checkinTime;

    /** 归还时间 yyyy-MM-dd HH:mm:ss */
    private String returnTime;

    /** 创建时间 yyyy-MM-dd HH:mm:ss */
    private String createTime;
}
