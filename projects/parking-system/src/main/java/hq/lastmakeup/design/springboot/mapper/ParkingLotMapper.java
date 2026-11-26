package hq.lastmakeup.design.springboot.mapper;

import hq.lastmakeup.design.springboot.entity.ParkingLot;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 停车场 Mapper（主表）。
 */
@Mapper
public interface ParkingLotMapper {

    @Select("SELECT * FROM parking_lot ORDER BY lot_id")
    List<ParkingLot> findAll();

    @Select("SELECT * FROM parking_lot WHERE status = 1 ORDER BY lot_id")
    List<ParkingLot> findEnabled();

    @Select("SELECT * FROM parking_lot WHERE lot_id = #{lotId}")
    ParkingLot findById(@Param("lotId") Long lotId);

    /**
     * 动态 SQL + 模糊查询，PageHelper 会在执行前自动拼接 LIMIT。
     */
    @Select("<script>" +
            "SELECT * FROM parking_lot " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'>" +
            "    AND (lot_name LIKE CONCAT('%', #{keyword}, '%') " +
            "         OR address LIKE CONCAT('%', #{keyword}, '%'))" +
            "  </if>" +
            "</where>" +
            " ORDER BY lot_id" +
            "</script>")
    List<ParkingLot> search(@Param("keyword") String keyword);

    @Select("SELECT COUNT(*) FROM parking_lot")
    long count();

    @Insert("INSERT INTO parking_lot(lot_name, address, total_spaces, hourly_rate, status, create_time) " +
            "VALUES(#{lotName}, #{address}, #{totalSpaces}, #{hourlyRate}, #{status}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "lotId")
    int insert(ParkingLot lot);

    @Update("UPDATE parking_lot SET lot_name = #{lotName}, address = #{address}, " +
            "total_spaces = #{totalSpaces}, hourly_rate = #{hourlyRate}, status = #{status} " +
            "WHERE lot_id = #{lotId}")
    int update(ParkingLot lot);

    @Delete("DELETE FROM parking_lot WHERE lot_id = #{lotId}")
    int delete(@Param("lotId") Long lotId);
}
