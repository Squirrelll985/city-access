package com.lab.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 预约趋势数据点：{ date: "11-01", count: 3 }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendVO {

    /** 日期，格式 MM-dd */
    private String date;

    /** 当天预约数量 */
    private Long count;
}
