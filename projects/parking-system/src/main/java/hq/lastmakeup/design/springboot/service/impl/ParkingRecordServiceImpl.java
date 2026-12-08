package hq.lastmakeup.design.springboot.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.ParkingLot;
import hq.lastmakeup.design.springboot.entity.ParkingRecord;
import hq.lastmakeup.design.springboot.mapper.ParkingLotMapper;
import hq.lastmakeup.design.springboot.mapper.ParkingRecordMapper;
import hq.lastmakeup.design.springboot.mapper.ParkingSpaceMapper;
import hq.lastmakeup.design.springboot.service.ParkingRecordService;
import hq.lastmakeup.design.springboot.vo.RecordVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * 停车记录业务实现。
 * addRecord 会同时写记录 + 占车位；completeRecord 会同时结算 + 释放车位。
 * 这些跨表操作由 transaction.xml 中的声明式事务保证一致性。
 */
@Service
public class ParkingRecordServiceImpl implements ParkingRecordService {

    @Autowired
    private ParkingRecordMapper parkingRecordMapper;

    @Autowired
    private ParkingSpaceMapper parkingSpaceMapper;

    @Autowired
    private ParkingLotMapper parkingLotMapper;

    @Override
    public PageInfo<RecordVO> page(String keyword, String status, Long lotId, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(parkingRecordMapper.search(keyword, status, lotId));
    }

    @Override
    public RecordVO get(Long recordId) {
        return parkingRecordMapper.findById(recordId);
    }

    @Override
    public void addRecord(ParkingRecord record) {
        if (record.getSpaceId() == null) {
            throw new IllegalArgumentException("请选择车位");
        }
        if (record.getPlateNo() == null || record.getPlateNo().trim().isEmpty()) {
            throw new IllegalArgumentException("车牌号不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime entry = record.getEntryTime() == null ? now : record.getEntryTime();
        if (entry.isAfter(now)) {
            throw new IllegalArgumentException("入场时间不能晚于当前时间");
        }
        if (parkingSpaceMapper.occupyFree(record.getSpaceId()) == 0) {
            throw new IllegalStateException("该车位已被占用、停用或不存在，请重新选择");
        }
        if (parkingRecordMapper.countActiveBySpace(record.getSpaceId()) > 0) {
            throw new IllegalStateException("该车位已有正在停车的记录");
        }

        record.setPlateNo(record.getPlateNo().trim().toUpperCase(Locale.ROOT));
        record.setEntryTime(entry);
        record.setStatus("PARKING");
        record.setFeeAmount(BigDecimal.ZERO);
        parkingRecordMapper.insert(record);

    }

    @Override
    public void completeRecord(Long recordId) {
        RecordVO record = parkingRecordMapper.findById(recordId);
        if (record == null) {
            throw new IllegalArgumentException("停车记录不存在");
        }
        if (!"PARKING".equals(record.getStatus())) {
            throw new IllegalStateException("该记录已经完成，不能重复结算");
        }

        LocalDateTime exitTime = LocalDateTime.now();
        Duration elapsed = Duration.between(record.getEntryTime(), exitTime);
        long minutes = Math.max(1, elapsed.toSeconds() / 60
                + (elapsed.toSeconds() % 60 != 0 || elapsed.getNano() != 0 ? 1 : 0));

        ParkingLot lot = parkingLotMapper.findById(record.getLotId());
        BigDecimal rate = lot == null ? new BigDecimal("5.00") : lot.getHourlyRate();
        long hours = 1 + (minutes - 1) / 60;
        BigDecimal fee = rate.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);

        ParkingRecord update = new ParkingRecord();
        update.setRecordId(recordId);
        update.setExitTime(exitTime);
        update.setDurationMinutes((int) minutes);
        update.setFeeAmount(fee);
        if (parkingRecordMapper.complete(update) == 0) {
            throw new IllegalStateException("该记录已经完成，不能重复结算");
        }

        // 释放车位：与结算在同一个事务中
        parkingSpaceMapper.releaseIfVacant(record.getSpaceId());
    }

    @Override
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的记录");
        }
        Set<Long> spaces = new TreeSet<>();
        for (Long id : ids) {
            RecordVO record = parkingRecordMapper.findById(id);
            if (record != null && "PARKING".equals(record.getStatus())) {
                spaces.add(record.getSpaceId());
            }
        }
        parkingRecordMapper.batchDelete(ids);
        spaces.forEach(parkingSpaceMapper::releaseIfVacant);
    }

    @Override
    public long count() {
        return parkingRecordMapper.count();
    }

    @Override
    public long countParking() {
        return parkingRecordMapper.countParking();
    }
}
