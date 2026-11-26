package com.lab.service;

import com.lab.common.PageResult;
import com.lab.dto.AuditDTO;
import com.lab.dto.ReservationDTO;
import com.lab.vo.ReservationVO;

import java.time.LocalDate;

/**
 * 预约服务
 */
public interface ReservationService {

    /** 创建预约 */
    ReservationVO create(ReservationDTO dto);

    /** 我的预约分页 */
    PageResult<ReservationVO> myPage(long page, long size, String status);

    /** 管理员预约分页 */
    PageResult<ReservationVO> adminPage(long page, long size, String status, String keyword, LocalDate date);

    /** 预约详情（本人或管理员） */
    ReservationVO detail(Long id);

    /** 取消预约（本人） */
    void cancel(Long id);

    /** 签到（本人，APPROVED -> USING） */
    void checkin(Long id);

    /** 归还（本人，USING/OVERDUE -> RETURNED） */
    void giveBack(Long id);

    /** 审批（管理员） */
    void audit(Long id, AuditDTO dto);

    /** 定时任务：把已过结束时间的 APPROVED 预约置为 OVERDUE */
    void autoOverdue();
}
