package com.lab.service;

import com.lab.common.PageResult;
import com.lab.dto.DeviceDTO;
import com.lab.vo.DeviceVO;
import com.lab.vo.SlotsVO;

import java.time.LocalDate;

/**
 * 设备服务
 */
public interface DeviceService {

    /** 分页条件查询 */
    PageResult<DeviceVO> page(long page, long size, String keyword, Long categoryId, String status);

    /** 设备详情（含分类名称） */
    DeviceVO detail(Long id);

    /** 新增设备 */
    DeviceVO create(DeviceDTO dto);

    /** 修改设备 */
    DeviceVO update(Long id, DeviceDTO dto);

    /** 删除设备（存在预约时报错） */
    void delete(Long id);

    /** 某日时段占用与可预约时段 */
    SlotsVO slots(Long id, LocalDate date);
}
