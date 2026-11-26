package hq.lastmakeup.design.springboot.service;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.ParkingRecord;
import hq.lastmakeup.design.springboot.vo.RecordVO;

import java.util.List;

/**
 * 停车记录业务接口。
 */
public interface ParkingRecordService {

    PageInfo<RecordVO> page(String keyword, String status, Long lotId, int pageNum, int pageSize);

    RecordVO get(Long recordId);

    void addRecord(ParkingRecord record);

    void completeRecord(Long recordId);

    void batchDelete(List<Long> ids);

    long count();

    long countParking();
}
