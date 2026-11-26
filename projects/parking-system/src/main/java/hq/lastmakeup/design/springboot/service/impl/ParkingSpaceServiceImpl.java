package hq.lastmakeup.design.springboot.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.ParkingSpace;
import hq.lastmakeup.design.springboot.mapper.ParkingLotMapper;
import hq.lastmakeup.design.springboot.mapper.ParkingRecordMapper;
import hq.lastmakeup.design.springboot.mapper.ParkingSpaceMapper;
import hq.lastmakeup.design.springboot.service.ParkingSpaceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 车位业务实现（从表）。
 * batchAdd / batchDelete 由 transaction.xml 统一配置声明式事务。
 */
@Service
public class ParkingSpaceServiceImpl implements ParkingSpaceService {

    @Autowired
    private ParkingSpaceMapper parkingSpaceMapper;

    @Autowired
    private ParkingLotMapper parkingLotMapper;

    @Autowired
    private ParkingRecordMapper parkingRecordMapper;

    @Override
    public PageInfo<ParkingSpace> page(Long lotId, String keyword, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(parkingSpaceMapper.search(lotId, keyword));
    }

    @Override
    public List<ParkingSpace> listFreeByLot(Long lotId) {
        return parkingSpaceMapper.findFreeByLotId(lotId);
    }

    @Override
    public ParkingSpace get(Long spaceId) {
        return parkingSpaceMapper.findById(spaceId);
    }

    @Override
    public void add(ParkingSpace space) {
        validate(space, null);
        if (space.getStatus() == null || space.getStatus().isEmpty()) {
            space.setStatus("FREE");
        }
        parkingSpaceMapper.insert(space);
    }

    @Override
    public void update(ParkingSpace space) {
        if (space.getSpaceId() == null) {
            throw new IllegalArgumentException("车位 ID 不能为空");
        }
        validate(space, space.getSpaceId());
        parkingSpaceMapper.update(space);
    }

    @Override
    public void delete(Long spaceId) {
        if (parkingRecordMapper.countActiveBySpace(spaceId) > 0) {
            throw new IllegalStateException("该车位还有正在停车的记录，不能删除");
        }
        parkingSpaceMapper.delete(spaceId);
    }

    @Override
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的车位");
        }
        for (Long id : ids) {
            if (parkingRecordMapper.countActiveBySpace(id) > 0) {
                throw new IllegalStateException("车位 " + id + " 还有正在停车的记录，不能删除");
            }
        }
        parkingSpaceMapper.batchDelete(ids);
    }

    @Override
    public void batchAdd(Long lotId, String prefix, String floorNo, String spaceType, int count) {
        if (parkingLotMapper.findById(lotId) == null) {
            throw new IllegalArgumentException("停车场不存在");
        }
        if (prefix == null || prefix.trim().isEmpty()) {
            throw new IllegalArgumentException("车位编号前缀不能为空");
        }
        if (count < 1 || count > 50) {
            throw new IllegalArgumentException("批量添加数量需在 1~50 之间");
        }
        if (spaceType == null || spaceType.isEmpty()) {
            spaceType = "NORMAL";
        }

        List<ParkingSpace> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            ParkingSpace space = new ParkingSpace();
            space.setLotId(lotId);
            space.setSpaceNo(String.format("%s-%03d", prefix.trim(), i));
            space.setFloorNo(floorNo);
            space.setSpaceType(spaceType);
            space.setStatus("FREE");
            list.add(space);
        }
        parkingSpaceMapper.batchInsert(list);
    }

    @Override
    public long count() {
        return parkingSpaceMapper.count();
    }

    @Override
    public long countFree() {
        return parkingSpaceMapper.countFree();
    }

    private void validate(ParkingSpace space, Long excludeSpaceId) {
        if (space.getLotId() == null) {
            throw new IllegalArgumentException("请选择所属停车场");
        }
        if (parkingLotMapper.findById(space.getLotId()) == null) {
            throw new IllegalArgumentException("所属停车场不存在");
        }
        if (space.getSpaceNo() == null || space.getSpaceNo().trim().isEmpty()) {
            throw new IllegalArgumentException("车位编号不能为空");
        }
        int sameNo = parkingSpaceMapper.countByLotAndNo(space.getLotId(), space.getSpaceNo().trim(), excludeSpaceId);
        if (sameNo > 0) {
            throw new IllegalArgumentException("该停车场内车位编号已存在");
        }
    }
}
