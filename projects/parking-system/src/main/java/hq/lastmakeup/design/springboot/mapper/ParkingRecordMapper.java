package hq.lastmakeup.design.springboot.mapper;

import hq.lastmakeup.design.springboot.entity.ParkingRecord;
import hq.lastmakeup.design.springboot.vo.RecordVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 停车记录 Mapper（业务表）。
 */
@Mapper
public interface ParkingRecordMapper {

    /**
     * 复杂联表查询：停车记录 + 车位 + 停车场。
     * 支持车牌/车主/车位/停车场模糊查询、状态筛选，分页由 PageHelper 完成。
     */
    @Select("<script>" +
            "SELECT r.*, s.space_no, s.floor_no, l.lot_id, l.lot_name " +
            "FROM parking_record r " +
            "JOIN parking_space s ON r.space_id = s.space_id " +
            "JOIN parking_lot l ON s.lot_id = l.lot_id " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'>" +
            "    AND (r.plate_no LIKE CONCAT('%', #{keyword}, '%') " +
            "         OR r.owner_name LIKE CONCAT('%', #{keyword}, '%') " +
            "         OR s.space_no LIKE CONCAT('%', #{keyword}, '%') " +
            "         OR l.lot_name LIKE CONCAT('%', #{keyword}, '%'))" +
            "  </if>" +
            "  <if test='status != null and status != \"\"'> AND r.status = #{status} </if>" +
            "  <if test='lotId != null'> AND l.lot_id = #{lotId} </if>" +
            "</where>" +
            " ORDER BY r.entry_time DESC, r.record_id DESC" +
            "</script>")
    List<RecordVO> search(@Param("keyword") String keyword,
                          @Param("status") String status,
                          @Param("lotId") Long lotId);

    @Select("SELECT r.*, s.space_no, s.floor_no, l.lot_id, l.lot_name " +
            "FROM parking_record r " +
            "JOIN parking_space s ON r.space_id = s.space_id " +
            "JOIN parking_lot l ON s.lot_id = l.lot_id " +
            "WHERE r.record_id = #{recordId}")
    RecordVO findById(@Param("recordId") Long recordId);

    @Insert("INSERT INTO parking_record(space_id, plate_no, owner_name, entry_time, status, fee_amount, create_time) " +
            "VALUES(#{spaceId}, #{plateNo}, #{ownerName}, #{entryTime}, 'PARKING', 0.00, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "recordId")
    int insert(ParkingRecord record);

    @Update("UPDATE parking_record SET exit_time = #{exitTime}, duration_minutes = #{durationMinutes}, " +
            "fee_amount = #{feeAmount}, status = 'COMPLETED' WHERE record_id = #{recordId} AND status = 'PARKING'")
    int complete(ParkingRecord record);

    @Delete("<script>" +
            "DELETE FROM parking_record WHERE record_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    int batchDelete(@Param("ids") List<Long> ids);

    @Select("SELECT COUNT(*) FROM parking_record")
    long count();

    @Select("SELECT COUNT(*) FROM parking_record WHERE status = 'PARKING'")
    long countParking();

    @Select("SELECT COUNT(*) FROM parking_record WHERE space_id = #{spaceId} AND status = 'PARKING'")
    int countActiveBySpace(@Param("spaceId") Long spaceId);
}
