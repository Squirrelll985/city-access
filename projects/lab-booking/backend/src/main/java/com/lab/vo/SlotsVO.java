package com.lab.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 某设备某日的时段情况
 */
@Data
public class SlotsVO {

    /** 日期 yyyy-MM-dd */
    private String date;

    /** 开放开始时间 */
    private String open;

    /** 开放结束时间 */
    private String close;

    /** 已被占用的时段 */
    private List<SlotVO> occupied = new ArrayList<>();

    /** 仍可预约的 2 小时时段 */
    private List<SlotVO> free = new ArrayList<>();
}
