package com.lab.vo;

import lombok.Data;

/**
 * 首页概览统计
 */
@Data
public class OverviewVO {

    /** 设备总数 */
    private Long deviceCount;

    /** 用户总数 */
    private Long userCount;

    /** 今日预约数 */
    private Long todayCount;

    /** 待审批预约数 */
    private Long pendingCount;

    /** 库存预警耗材数 */
    private Long lowStockCount;

    /** 我的待审批预约数 */
    private Long myPending;

    /** 我的使用中预约数 */
    private Long myUsing;

    /** 我的已完成预约数 */
    private Long myFinished;

    /** 我的预约总数 */
    private Long myTotal;
}
