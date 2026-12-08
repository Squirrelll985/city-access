package hq.lastmakeup.design.springboot.mapper;

import hq.lastmakeup.design.springboot.entity.ParkingSpace;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 车位 Mapper（从表）。
 */
@Mapper
public interface ParkingSpaceMapper {

    /**
     * 车位列表：联表带出停车场名称，支持按停车场和关键字筛选。
     */
    @Select("<script>" +
            "SELECT s.*, l.lot_name " +
            "FROM parking_space s LEFT JOIN parking_lot l ON s.lot_id = l.lot_id " +
            "<where>" +
            "  <if test='lotId != null'> AND s.lot_id = #{lotId} </if>" +
            "  <if test='keyword != null and keyword != \"\"'>" +
            "    AND (s.space_no LIKE CONCAT('%', #{keyword}, '%') " +
            "         OR l.lot_name LIKE CONCAT('%', #{keyword}, '%'))" +
            "  </if>" +
            "</where>" +
            " ORDER BY s.space_id" +
            "</script>")
    List<ParkingSpace> search(@Param("lotId") Long lotId, @Param("keyword") String keyword);

    @Select("SELECT s.*, l.lot_name FROM parking_space s LEFT JOIN parking_lot l ON s.lot_id = l.lot_id " +
            "WHERE s.space_id = #{spaceId}")
    ParkingSpace findById(@Param("spaceId") Long spaceId);

    /**
     * 新增停车记录时，根据主表停车场动态加载空闲车位。
     */
    @Select("SELECT * FROM parking_space WHERE lot_id = #{lotId} AND status = 'FREE' ORDER BY space_no")
    List<ParkingSpace> findFreeByLotId(@Param("lotId") Long lotId);

    @Select("SELECT COUNT(*) FROM parking_space WHERE lot_id = #{lotId}")
    long countByLotId(@Param("lotId") Long lotId);

    /**
     * 同一停车场内车位编号不能重复；修改时排除当前车位。
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM parking_space " +
            "WHERE lot_id = #{lotId} AND space_no = #{spaceNo} " +
            "<if test='spaceId != null'> AND space_id != #{spaceId} </if>" +
            "</script>")
    int countByLotAndNo(@Param("lotId") Long lotId,
                        @Param("spaceNo") String spaceNo,
                        @Param("spaceId") Long spaceId);

    @Select("SELECT COUNT(*) FROM parking_space")
    long count();

    @Select("SELECT COUNT(*) FROM parking_space WHERE status = 'FREE'")
    long countFree();

    @Insert("INSERT INTO parking_space(lot_id, space_no, floor_no, space_type, status, create_time) " +
            "VALUES(#{lotId}, #{spaceNo}, #{floorNo}, #{spaceType}, #{status}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "spaceId")
    int insert(ParkingSpace space);

    @Update("UPDATE parking_space SET lot_id = #{lotId}, space_no = #{spaceNo}, floor_no = #{floorNo}, " +
            "space_type = #{spaceType}, status = #{status} WHERE space_id = #{spaceId}")
    int update(ParkingSpace space);

    @Delete("DELETE FROM parking_space WHERE space_id = #{spaceId}")
    int delete(@Param("spaceId") Long spaceId);

    @Update("UPDATE parking_space SET status = #{status} WHERE space_id = #{spaceId}")
    int updateStatus(@Param("spaceId") Long spaceId, @Param("status") String status);

    @Update("UPDATE parking_space SET status = 'OCCUPIED' WHERE space_id = #{spaceId} AND status = 'FREE'")
    int occupyFree(@Param("spaceId") Long spaceId);

    @Update("UPDATE parking_space SET status = 'FREE' WHERE space_id = #{spaceId} AND status = 'OCCUPIED' "
            + "AND NOT EXISTS (SELECT 1 FROM parking_record WHERE space_id = #{spaceId} AND status = 'PARKING')")
    int releaseIfVacant(@Param("spaceId") Long spaceId);

    /**
     * 批量删除，使用 <foreach> 生成 IN (...)。
     */
    @Delete("<script>" +
            "DELETE FROM parking_space WHERE space_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    int batchDelete(@Param("ids") List<Long> ids);

    /**
     * 批量添加车位，一次事务插入多条。
     */
    @Insert("<script>" +
            "INSERT INTO parking_space(lot_id, space_no, floor_no, space_type, status, create_time) VALUES " +
            "<foreach collection='list' item='s' separator=','>" +
            "(#{s.lotId}, #{s.spaceNo}, #{s.floorNo}, #{s.spaceType}, #{s.status}, NOW())" +
            "</foreach>" +
            "</script>")
    int batchInsert(@Param("list") List<ParkingSpace> list);
}
