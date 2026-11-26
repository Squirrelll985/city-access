package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BizException;
import com.lab.common.PageResult;
import com.lab.dto.DeviceDTO;
import com.lab.entity.Device;
import com.lab.entity.DeviceCategory;
import com.lab.entity.Reservation;
import com.lab.mapper.DeviceCategoryMapper;
import com.lab.mapper.DeviceMapper;
import com.lab.mapper.ReservationMapper;
import com.lab.service.DeviceService;
import com.lab.vo.DeviceVO;
import com.lab.vo.SlotVO;
import com.lab.vo.SlotsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 设备实现：CRUD、分页查询、时段计算
 */
@Service
@RequiredArgsConstructor
public class DeviceServiceImpl implements DeviceService {

    /** 开放时段 08:00 - 20:00，按 2 小时切分 */
    private static final LocalTime OPEN_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSE_TIME = LocalTime.of(20, 0);
    private static final int SLOT_HOURS = 2;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final DeviceMapper deviceMapper;
    private final DeviceCategoryMapper categoryMapper;
    private final ReservationMapper reservationMapper;

    @Override
    public PageResult<DeviceVO> page(long page, long size, String keyword, Long categoryId, String status) {
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        Page<DeviceVO> p = new Page<>(current, pageSize);
        return PageResult.of(deviceMapper.selectVoPage(p, keyword, categoryId, status));
    }

    @Override
    public DeviceVO detail(Long id) {
        DeviceVO vo = deviceMapper.selectVoById(id);
        if (vo == null) {
            throw new BizException("设备不存在");
        }
        return vo;
    }

    @Override
    public DeviceVO create(DeviceDTO dto) {
        checkCodeUnique(dto.getCode(), null);
        checkCategory(dto.getCategoryId());

        Device device = new Device();
        fillDevice(device, dto);
        deviceMapper.insert(device);
        return deviceMapper.selectVoById(device.getId());
    }

    @Override
    public DeviceVO update(Long id, DeviceDTO dto) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BizException("设备不存在");
        }
        checkCodeUnique(dto.getCode(), id);
        checkCategory(dto.getCategoryId());

        Device update = new Device();
        update.setId(id);
        fillDevice(update, dto);
        deviceMapper.updateById(update);
        return deviceMapper.selectVoById(id);
    }

    @Override
    public void delete(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BizException("设备不存在");
        }
        // 设备已有预约记录时禁止删除，避免破坏历史数据（数据库外键同样会阻止）
        long reservationCount = reservationMapper.countByDevice(id);
        if (reservationCount > 0) {
            throw new BizException("该设备存在预约记录，无法删除");
        }
        deviceMapper.deleteById(id);
    }

    @Override
    public SlotsVO slots(Long id, LocalDate date) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BizException("设备不存在");
        }
        LocalDate day = date == null ? LocalDate.now() : date;

        // 查询当天占用该设备的预约（PENDING/APPROVED/USING/OVERDUE 均视为占用）
        List<Reservation> reservations = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getDeviceId, id)
                .eq(Reservation::getReserveDate, day)
                .in(Reservation::getStatus, "PENDING", "APPROVED", "USING", "OVERDUE")
                .orderByAsc(Reservation::getStartTime));

        SlotsVO vo = new SlotsVO();
        vo.setDate(day.toString());
        vo.setOpen(OPEN_TIME.format(TIME_FORMATTER));
        vo.setClose(CLOSE_TIME.format(TIME_FORMATTER));

        List<SlotVO> occupied = new ArrayList<>();
        for (Reservation reservation : reservations) {
            occupied.add(new SlotVO(
                    reservation.getStartTime().format(TIME_FORMATTER),
                    reservation.getEndTime().format(TIME_FORMATTER),
                    reservation.getStatus()));
        }
        vo.setOccupied(occupied);

        // 按 2 小时切分开放时段，逐个判断是否与已占用时段重叠
        List<SlotVO> free = new ArrayList<>();
        LocalTime cursor = OPEN_TIME;
        while (cursor.isBefore(CLOSE_TIME)) {
            LocalTime slotEnd = cursor.plusHours(SLOT_HOURS);
            if (slotEnd.isAfter(CLOSE_TIME)) {
                slotEnd = CLOSE_TIME;
            }
            boolean occupiedSlot = false;
            for (Reservation reservation : reservations) {
                // 两个区间重叠的判定：newStart < oldEnd && newEnd > oldStart
                if (cursor.isBefore(reservation.getEndTime()) && slotEnd.isAfter(reservation.getStartTime())) {
                    occupiedSlot = true;
                    break;
                }
            }
            if (!occupiedSlot) {
                free.add(new SlotVO(cursor.format(TIME_FORMATTER), slotEnd.format(TIME_FORMATTER), null));
            }
            cursor = slotEnd;
        }
        vo.setFree(free);
        return vo;
    }

    /** 把 DTO 中的字段填充到实体（新增/修改共用） */
    private void fillDevice(Device device, DeviceDTO dto) {
        device.setCode(dto.getCode());
        device.setName(dto.getName());
        device.setCategoryId(dto.getCategoryId());
        device.setLocation(dto.getLocation());
        device.setImage(dto.getImage());
        device.setDescription(dto.getDescription());
        device.setStatus(dto.getStatus() == null ? "AVAILABLE" : dto.getStatus());
        device.setNeedApprove(dto.getNeedApprove() == null ? 1 : dto.getNeedApprove());
        device.setMaxHours(dto.getMaxHours() == null ? 4 : dto.getMaxHours());
    }

    /** 设备编号唯一校验 */
    private void checkCodeUnique(String code, Long excludeId) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<Device>().eq(Device::getCode, code);
        if (excludeId != null) {
            wrapper.ne(Device::getId, excludeId);
        }
        Long count = deviceMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException("设备编号已存在");
        }
    }

    /** 分类必须存在 */
    private void checkCategory(Long categoryId) {
        DeviceCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BizException("设备分类不存在");
        }
    }
}
