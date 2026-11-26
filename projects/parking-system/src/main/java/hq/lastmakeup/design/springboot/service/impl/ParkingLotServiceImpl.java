package hq.lastmakeup.design.springboot.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.ParkingLot;
import hq.lastmakeup.design.springboot.mapper.ParkingLotMapper;
import hq.lastmakeup.design.springboot.mapper.ParkingSpaceMapper;
import hq.lastmakeup.design.springboot.service.ParkingLotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * 停车场业务实现（主表）。
 */
@Service
public class ParkingLotServiceImpl implements ParkingLotService {

    @Autowired
    private ParkingLotMapper parkingLotMapper;

    @Autowired
    private ParkingSpaceMapper parkingSpaceMapper;

    @Override
    public PageInfo<ParkingLot> page(String keyword, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(parkingLotMapper.search(keyword));
    }

    @Override
    public List<ParkingLot> listEnabled() {
        return parkingLotMapper.findEnabled();
    }

    @Override
    public ParkingLot get(Long lotId) {
        return parkingLotMapper.findById(lotId);
    }

    @Override
    public void add(ParkingLot lot) {
        validate(lot);
        if (lot.getStatus() == null) {
            lot.setStatus(1);
        }
        parkingLotMapper.insert(lot);
    }

    @Override
    public void update(ParkingLot lot) {
        if (lot.getLotId() == null) {
            throw new IllegalArgumentException("停车场 ID 不能为空");
        }
        validate(lot);
        parkingLotMapper.update(lot);
    }

    @Override
    public void delete(Long lotId) {
        if (parkingSpaceMapper.countByLotId(lotId) > 0) {
            throw new IllegalStateException("该停车场下还有车位，不能直接删除");
        }
        parkingLotMapper.delete(lotId);
    }

    @Override
    public long count() {
        return parkingLotMapper.count();
    }

    private void validate(ParkingLot lot) {
        if (lot.getLotName() == null || lot.getLotName().trim().isEmpty()) {
            throw new IllegalArgumentException("停车场名称不能为空");
        }
        if (lot.getTotalSpaces() == null || lot.getTotalSpaces() < 0) {
            throw new IllegalArgumentException("车位总数不能小于 0");
        }
        if (lot.getHourlyRate() == null || lot.getHourlyRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("收费标准不能小于 0");
        }
    }
}
