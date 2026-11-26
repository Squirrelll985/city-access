package hq.lastmakeup.design.springboot.entity;

import java.time.LocalDateTime;

/**
 * 车位实体（从表），通过 lotId 关联停车场。
 * lotName 不是表字段，用于联表查询时展示主表名称。
 */
public class ParkingSpace {

    private Long spaceId;
    private Long lotId;
    private String spaceNo;
    private String floorNo;
    private String spaceType;
    private String status;
    private LocalDateTime createTime;

    /** 联表查询出来的停车场名称，不参与增删改。 */
    private String lotName;

    public Long getSpaceId() {
        return spaceId;
    }

    public void setSpaceId(Long spaceId) {
        this.spaceId = spaceId;
    }

    public Long getLotId() {
        return lotId;
    }

    public void setLotId(Long lotId) {
        this.lotId = lotId;
    }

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

    public String getSpaceType() {
        return spaceType;
    }

    public void setSpaceType(String spaceType) {
        this.spaceType = spaceType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getLotName() {
        return lotName;
    }

    public void setLotName(String lotName) {
        this.lotName = lotName;
    }
}
