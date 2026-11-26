package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BizException;
import com.lab.common.PageResult;
import com.lab.dto.AuditDTO;
import com.lab.dto.ReservationDTO;
import com.lab.entity.CreditLog;
import com.lab.entity.Device;
import com.lab.entity.Notice;
import com.lab.entity.Reservation;
import com.lab.entity.SysUser;
import com.lab.mapper.CreditLogMapper;
import com.lab.mapper.DeviceMapper;
import com.lab.mapper.NoticeMapper;
import com.lab.mapper.ReservationMapper;
import com.lab.mapper.SysUserMapper;
import com.lab.security.UserContext;
import com.lab.service.ReservationService;
import com.lab.vo.ReservationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 预约业务实现
 * <p>包含：创建校验、单号生成、取消/签到/归还、审批、超时定时任务与信用分流水。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    /** 预约状态常量 */
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final String STATUS_USING = "USING";
    private static final String STATUS_RETURNED = "RETURNED";
    private static final String STATUS_OVERDUE = "OVERDUE";

    /** 单号日期部分格式：yyyyMMdd */
    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 单号生成串行锁，配合唯一索引兜底，保证并发下不重复 */
    private static final Object ORDER_LOCK = new Object();

    private final ReservationMapper reservationMapper;
    private final DeviceMapper deviceMapper;
    private final SysUserMapper userMapper;
    private final NoticeMapper noticeMapper;
    private final CreditLogMapper creditLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReservationVO create(ReservationDTO dto) {
        Long userId = UserContext.requireUserId();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "登录状态异常，请重新登录");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("账号已被禁用，暂不能预约");
        }
        // 规则：信用分低于 60 禁止预约
        if (user.getCreditScore() == null || user.getCreditScore() < 60) {
            throw new BizException("信用分不足 60，暂不能预约");
        }

        Device device = deviceMapper.selectById(dto.getDeviceId());
        if (device == null) {
            throw new BizException("预约设备不存在");
        }
        if (!"AVAILABLE".equals(device.getStatus())) {
            throw new BizException("该设备当前不可预约，请选择其他设备");
        }
        // 规则：预约日期不得早于今天
        if (dto.getReserveDate().isBefore(LocalDate.now())) {
            throw new BizException("预约日期不能早于今天");
        }
        // 规则：开始时间必须早于结束时间
        if (!dto.getStartTime().isBefore(dto.getEndTime())) {
            throw new BizException("开始时间必须早于结束时间");
        }
        // 规则：时长不得超过设备允许的最大时长
        int maxHours = device.getMaxHours() == null ? 4 : device.getMaxHours();
        long minutes = Duration.between(dto.getStartTime(), dto.getEndTime()).toMinutes();
        if (minutes > maxHours * 60L) {
            throw new BizException("单次预约时长不能超过 " + maxHours + " 小时");
        }
        // 规则：同设备同日时段不能重叠（PENDING/APPROVED/USING/OVERDUE 均占用时段）
        Long overlap = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getDeviceId, dto.getDeviceId())
                .eq(Reservation::getReserveDate, dto.getReserveDate())
                .in(Reservation::getStatus, STATUS_PENDING, STATUS_APPROVED, STATUS_USING, STATUS_OVERDUE)
                .lt(Reservation::getStartTime, dto.getEndTime())
                .gt(Reservation::getEndTime, dto.getStartTime()));
        if (overlap != null && overlap > 0) {
            throw new BizException("该时段已被预约，请选择其他时段");
        }

        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setDeviceId(dto.getDeviceId());
        reservation.setReserveDate(dto.getReserveDate());
        reservation.setStartTime(dto.getStartTime());
        reservation.setEndTime(dto.getEndTime());
        reservation.setPurpose(dto.getPurpose());
        reservation.setAttachment(dto.getAttachment());
        // 需要审批 -> PENDING；不需要审批 -> 直接 APPROVED
        boolean needApprove = device.getNeedApprove() == null || device.getNeedApprove() == 1;
        reservation.setStatus(needApprove ? STATUS_PENDING : STATUS_APPROVED);
        if (!needApprove) {
            reservation.setApproveTime(LocalDateTime.now());
        }

        // 生成单号并入库（并发下由唯一索引 uk_order_no 兜底）
        insertWithOrderNo(reservation);

        String timeRange = dto.getReserveDate().format(DATE_FORMAT) + " "
                + dto.getStartTime().format(TIME_FORMAT) + "-" + dto.getEndTime().format(TIME_FORMAT);
        if (needApprove) {
            sendNotice(userId, "预约提交成功",
                    "您已提交「" + device.getName() + "」" + timeRange + " 的预约，单号 "
                            + reservation.getOrderNo() + "，请等待管理员审批。", "AUDIT");
        } else {
            sendNotice(userId, "预约成功",
                    "您已成功预约「" + device.getName() + "」" + timeRange + "，单号 "
                            + reservation.getOrderNo() + "，请按时使用。", "SYSTEM");
        }
        log.info("用户 {} 创建预约 {}", userId, reservation.getOrderNo());
        return reservationMapper.selectVoById(reservation.getId());
    }

    @Override
    public PageResult<ReservationVO> myPage(long page, long size, String status) {
        Long userId = UserContext.requireUserId();
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        Page<ReservationVO> p = new Page<>(current, pageSize);
        return PageResult.of(reservationMapper.selectVoPage(p, userId, status, null, null));
    }

    @Override
    public PageResult<ReservationVO> adminPage(long page, long size, String status, String keyword, LocalDate date) {
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        Page<ReservationVO> p = new Page<>(current, pageSize);
        return PageResult.of(reservationMapper.selectVoPage(p, null, status, keyword, date));
    }

    @Override
    public ReservationVO detail(Long id) {
        ReservationVO vo = reservationMapper.selectVoById(id);
        if (vo == null) {
            throw new BizException("预约不存在");
        }
        if (!UserContext.isAdmin() && !vo.getUserId().equals(UserContext.getUserId())) {
            throw new BizException(403, "无权限查看他人的预约");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        Reservation reservation = getExisting(id);
        checkOwner(reservation);
        if (!STATUS_PENDING.equals(reservation.getStatus()) && !STATUS_APPROVED.equals(reservation.getStatus())) {
            throw new BizException("当前预约状态不可取消");
        }
        // 规则：距开始时间不足 2 小时取消扣 5 分
        LocalDateTime start = LocalDateTime.of(reservation.getReserveDate(), reservation.getStartTime());
        if (LocalDateTime.now().isAfter(start.minusHours(2))) {
            changeCredit(reservation.getUserId(), -5, "CANCEL", "临近使用时段取消预约，扣5分");
        }
        reservation.setStatus(STATUS_CANCELLED);
        reservation.setRejectReason("用户主动取消");
        reservationMapper.updateById(reservation);
        sendNotice(reservation.getUserId(), "预约已取消",
                "您已取消" + describe(reservation) + " 的预约。", "SYSTEM");
        log.info("用户 {} 取消预约 {}", reservation.getUserId(), reservation.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkin(Long id) {
        Reservation reservation = getExisting(id);
        checkOwner(reservation);
        if (!STATUS_APPROVED.equals(reservation.getStatus())) {
            throw new BizException("只有已通过的预约才能签到");
        }
        reservation.setStatus(STATUS_USING);
        reservation.setCheckinTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);
        log.info("用户 {} 签到预约 {}", reservation.getUserId(), reservation.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void giveBack(Long id) {
        Reservation reservation = getExisting(id);
        checkOwner(reservation);
        String oldStatus = reservation.getStatus();
        if (!STATUS_USING.equals(oldStatus) && !STATUS_OVERDUE.equals(oldStatus)) {
            throw new BizException("当前预约状态不可归还");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = LocalDateTime.of(reservation.getReserveDate(), reservation.getEndTime());

        reservation.setStatus(STATUS_RETURNED);
        reservation.setReturnTime(now);
        reservationMapper.updateById(reservation);

        if (STATUS_OVERDUE.equals(oldStatus)) {
            // 定时任务已扣过分，归还时不再重复扣分
            sendNotice(reservation.getUserId(), "设备已归还",
                    describe(reservation) + " 已逾期归还，本次不再重复扣分，请后续按时归还。", "SYSTEM");
        } else if (now.isAfter(end)) {
            changeCredit(reservation.getUserId(), -8, "OVERDUE", "预约逾期归还，扣8分");
            sendNotice(reservation.getUserId(), "设备逾期归还",
                    describe(reservation) + " 已逾期归还，信用分扣减 8 分。", "SYSTEM");
        } else {
            changeCredit(reservation.getUserId(), 1, "RETURN", "按时归还设备，加1分");
            sendNotice(reservation.getUserId(), "设备已归还",
                    describe(reservation) + " 已按时归还，信用分加 1 分。", "SYSTEM");
        }
        log.info("用户 {} 归还预约 {}", reservation.getUserId(), reservation.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, AuditDTO dto) {
        Reservation reservation = getExisting(id);
        if (!STATUS_PENDING.equals(reservation.getStatus())) {
            throw new BizException("该预约已处理，不能重复审批");
        }
        boolean approve = Boolean.TRUE.equals(dto.getApprove());
        if (!approve && !StringUtils.hasText(dto.getReason())) {
            throw new BizException("请填写驳回原因");
        }
        reservation.setStatus(approve ? STATUS_APPROVED : STATUS_REJECTED);
        reservation.setApproveBy(UserContext.requireUserId());
        reservation.setApproveTime(LocalDateTime.now());
        if (!approve) {
            reservation.setRejectReason(dto.getReason());
        }
        reservationMapper.updateById(reservation);

        if (approve) {
            sendNotice(reservation.getUserId(), "预约审批通过",
                    "您预约的" + describe(reservation) + " 已通过审批，请按时签到使用。", "AUDIT");
        } else {
            sendNotice(reservation.getUserId(), "预约被驳回",
                    "您预约的" + describe(reservation) + " 被驳回，原因：" + dto.getReason(), "AUDIT");
        }
        log.info("管理员 {} 审批预约 {}，结果：{}", UserContext.getUserId(), reservation.getOrderNo(),
                approve ? "通过" : "驳回");
    }

    /**
     * 定时任务：每 5 分钟扫描一次，把已过结束时间的 APPROVED 预约置为 OVERDUE
     * <p>状态变更后不会被再次扫描，因此同一单只扣一次分。</p>
     */
    @Override
    @Scheduled(cron = "0 */5 * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void autoOverdue() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getStatus, STATUS_APPROVED)
                .and(w -> w.lt(Reservation::getReserveDate, today)
                        .or(x -> x.eq(Reservation::getReserveDate, today)
                                .lt(Reservation::getEndTime, now))));
        if (list.isEmpty()) {
            return;
        }
        for (Reservation reservation : list) {
            reservation.setStatus(STATUS_OVERDUE);
            reservationMapper.updateById(reservation);
            changeCredit(reservation.getUserId(), -8, "OVERDUE", "预约超时未归还，扣8分");
            sendNotice(reservation.getUserId(), "预约逾期提醒",
                    describe(reservation) + " 已超过结束时间仍未归还，系统已标记为逾期并扣减信用分 8 分。", "REMIND");
            log.info("预约 {} 已自动标记为逾期", reservation.getOrderNo());
        }
        log.info("定时任务处理逾期预约 {} 条", list.size());
    }

    /** 生成单号并插入：R + yyyyMMdd + 4 位当天序号 */
    private void insertWithOrderNo(Reservation reservation) {
        String prefix = "R" + LocalDate.now().format(ORDER_DATE_FORMAT);
        synchronized (ORDER_LOCK) {
            Long todayCount = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                    .likeRight(Reservation::getOrderNo, prefix));
            int startSeq = (todayCount == null ? 0 : todayCount.intValue()) + 1;
            for (int i = 0; i < 50; i++) {
                reservation.setId(null);
                reservation.setOrderNo(prefix + String.format("%04d", startSeq + i));
                try {
                    reservationMapper.insert(reservation);
                    return;
                } catch (DuplicateKeyException e) {
                    // 唯一索引冲突说明序号已被占用，顺延重试
                    log.warn("预约单号 {} 已存在，自动顺延", reservation.getOrderNo());
                }
            }
        }
        throw new BizException("当前预约人数较多，请稍后重试");
    }

    /** 信用分变更：写入用户表并记录 credit_log，分值限定在 0-100 */
    private void changeCredit(Long userId, int delta, String bizType, String reason) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        int oldScore = user.getCreditScore() == null ? 100 : user.getCreditScore();
        int newScore = Math.max(0, Math.min(100, oldScore + delta));
        if (newScore == oldScore) {
            return;
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setCreditScore(newScore);
        userMapper.updateById(update);

        CreditLog creditLog = new CreditLog();
        creditLog.setUserId(userId);
        creditLog.setChangeValue(newScore - oldScore);
        creditLog.setBizType(bizType);
        creditLog.setReason(reason);
        creditLogMapper.insert(creditLog);
    }

    /** 写一条站内通知 */
    private void sendNotice(Long userId, String title, String content, String type) {
        Notice notice = new Notice();
        notice.setUserId(userId);
        notice.setTitle(cut(title, 100));
        notice.setContent(cut(content, 500));
        notice.setType(type);
        notice.setIsRead(0);
        noticeMapper.insert(notice);
    }

    private String cut(String text, int maxLength) {
        if (text == null) {
            return null;
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    /** 预约的可读描述：设备名 + 日期 + 时段 */
    private String describe(Reservation reservation) {
        Device device = deviceMapper.selectById(reservation.getDeviceId());
        String deviceName = device == null ? "设备" : device.getName();
        return "「" + deviceName + "」" + reservation.getReserveDate().format(DATE_FORMAT) + " "
                + reservation.getStartTime().format(TIME_FORMAT) + "-"
                + reservation.getEndTime().format(TIME_FORMAT);
    }

    /** 查询预约，不存在直接抛业务异常 */
    private Reservation getExisting(Long id) {
        Reservation reservation = reservationMapper.selectById(id);
        if (reservation == null) {
            throw new BizException("预约不存在");
        }
        return reservation;
    }

    /** 只能操作自己的预约 */
    private void checkOwner(Reservation reservation) {
        Long userId = UserContext.requireUserId();
        if (!reservation.getUserId().equals(userId)) {
            throw new BizException(403, "无权限操作他人的预约");
        }
    }
}
