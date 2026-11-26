package com.lab.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.dto.DeviceDTO;
import com.lab.service.DeviceService;
import com.lab.vo.DeviceVO;
import com.lab.vo.SlotsVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 设备接口（写操作仅管理员）
 */
@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    /** 分页条件查询：page,size,keyword,categoryId,status */
    @GetMapping
    public Result<PageResult<DeviceVO>> page(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) Long categoryId,
                                             @RequestParam(required = false) String status) {
        return Result.success(deviceService.page(page, size, keyword, categoryId, status));
    }

    /** 设备详情（含 categoryName） */
    @GetMapping("/{id}")
    public Result<DeviceVO> detail(@PathVariable Long id) {
        return Result.success(deviceService.detail(id));
    }

    /** 新增设备 */
    @PostMapping
    public Result<DeviceVO> create(@Valid @RequestBody DeviceDTO dto) {
        return Result.success(deviceService.create(dto));
    }

    /** 修改设备 */
    @PutMapping("/{id}")
    public Result<DeviceVO> update(@PathVariable Long id, @Valid @RequestBody DeviceDTO dto) {
        return Result.success(deviceService.update(id, dto));
    }

    /** 删除设备（存在预约时报错） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.success();
    }

    /** 某日时段占用与可预约时段 */
    @GetMapping("/{id}/slots")
    public Result<SlotsVO> slots(@PathVariable Long id,
                                 @RequestParam(required = false)
                                 @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.success(deviceService.slots(id, date));
    }
}
