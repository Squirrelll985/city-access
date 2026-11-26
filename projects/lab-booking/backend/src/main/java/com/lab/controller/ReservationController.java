package com.lab.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.dto.AuditDTO;
import com.lab.dto.ReservationDTO;
import com.lab.service.ReservationService;
import com.lab.vo.ReservationVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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
 * 预约接口
 */
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    /** 创建预约 */
    @PostMapping
    public Result<ReservationVO> create(@Valid @RequestBody ReservationDTO dto) {
        return Result.success(reservationService.create(dto));
    }

    /** 我的预约分页 */
    @GetMapping("/my")
    public Result<PageResult<ReservationVO>> myPage(@RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "10") long size,
                                                    @RequestParam(required = false) String status) {
        return Result.success(reservationService.myPage(page, size, status));
    }

    /** 管理员预约分页：keyword 匹配设备名/预约人/单号，date 精确匹配日期 */
    @GetMapping
    public Result<PageResult<ReservationVO>> adminPage(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false)
                                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.success(reservationService.adminPage(page, size, status, keyword, date));
    }

    /** 预约详情（本人或管理员） */
    @GetMapping("/{id}")
    public Result<ReservationVO> detail(@PathVariable Long id) {
        return Result.success(reservationService.detail(id));
    }

    /** 取消预约 */
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        reservationService.cancel(id);
        return Result.success();
    }

    /** 签到 */
    @PutMapping("/{id}/checkin")
    public Result<Void> checkin(@PathVariable Long id) {
        reservationService.checkin(id);
        return Result.success();
    }

    /** 归还 */
    @PutMapping("/{id}/return")
    public Result<Void> giveBack(@PathVariable Long id) {
        reservationService.giveBack(id);
        return Result.success();
    }

    /** 审批（管理员） */
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        reservationService.audit(id, dto);
        return Result.success();
    }
}
