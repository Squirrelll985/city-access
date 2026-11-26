package hq.lastmakeup.design.springboot.service;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.ParkingSpace;

import java.util.List;

/**
 * 车位业务接口。
 */
public interface ParkingSpaceService {

    PageInfo<ParkingSpace> page(Long lotId, String keyword, int pageNum, int pageSize);

    List<ParkingSpace> listFreeByLot(Long lotId);

    ParkingSpace get(Long spaceId);

    void add(ParkingSpace space);

    void update(ParkingSpace space);

    void delete(Long spaceId);

    void batchDelete(List<Long> ids);

    void batchAdd(Long lotId, String prefix, String floorNo, String spaceType, int count);

    long count();

    long countFree();
}
