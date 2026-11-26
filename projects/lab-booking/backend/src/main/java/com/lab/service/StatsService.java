package com.lab.service;

import com.lab.vo.DeviceUsageVO;
import com.lab.vo.NameValueVO;
import com.lab.vo.OverviewVO;
import com.lab.vo.TrendVO;

import java.util.List;

/**
 * 数据统计服务
 */
public interface StatsService {

    /** 首页概览 */
    OverviewVO overview();

    /** 近 N 天预约趋势 */
    List<TrendVO> trend(int days);

    /** 设备使用排行 */
    List<DeviceUsageVO> deviceUsage(int limit);

    /** 预约状态分布（中文名称） */
    List<NameValueVO> statusDistribution();

    /** 设备分类分布 */
    List<NameValueVO> categoryDistribution();
}
