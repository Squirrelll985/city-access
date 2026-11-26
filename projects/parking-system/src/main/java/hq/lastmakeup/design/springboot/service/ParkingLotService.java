package hq.lastmakeup.design.springboot.service;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.ParkingLot;

import java.util.List;

/**
 * 停车场业务接口。
 */
public interface ParkingLotService {

    PageInfo<ParkingLot> page(String keyword, int pageNum, int pageSize);

    List<ParkingLot> listEnabled();

    ParkingLot get(Long lotId);

    void add(ParkingLot lot);

    void update(ParkingLot lot);

    void delete(Long lotId);

    long count();
}
