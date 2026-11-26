package hq.lastmakeup.design.springboot.vo;

import hq.lastmakeup.design.springboot.entity.ParkingRecord;

/**
 * 停车记录联表查询结果。
 * 除停车记录本身外，还包含车位编号、楼层、停车场名称。
 */
public class RecordVO extends ParkingRecord {

    private String spaceNo;
    private String floorNo;
    private Long lotId;
    private String lotName;

    public String getSpaceNo() {
        return spaceNo;
    }

    public void setSpaceNo(String spaceNo) {
        this.spaceNo = spaceNo;
    }

    public String getFloorNo() {
        return floorNo;
    }

    public void setFloorNo(String floorNo) {
        this.floorNo = floorNo;
    }

    public Long getLotId() {
        return lotId;
    }

    public void setLotId(Long lotId) {
        this.lotId = lotId;
    }

    public String getLotName() {
        return lotName;
    }

    public void setLotName(String lotName) {
        this.lotName = lotName;
    }
}
