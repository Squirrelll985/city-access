package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.entity.Reservation;
import com.lab.vo.ReservationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 预约 Mapper
 * <p>列表/详情统一走联表查询，时间字段直接格式化为约定格式；
 * 统计类查询使用 @Select 注解 SQL。</p>
 */
@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    /**
     * 预约分页查询（我的预约 / 管理员预约列表共用）
     * userId 不为空时只查该用户；keyword 匹配设备名、预约人姓名、单号。
     */
    @Select("""
            <script>
            SELECT r.id, r.order_no, r.user_id, u.real_name AS user_name, u.student_no AS user_no,
                   r.device_id, d.name AS device_name, d.code AS device_code, d.location,
                   DATE_FORMAT(r.reserve_date, '%Y-%m-%d') AS reserve_date,
                   DATE_FORMAT(r.start_time, '%H:%i') AS start_time,
                   DATE_FORMAT(r.end_time, '%H:%i') AS end_time,
                   r.purpose, r.attachment, r.status, r.reject_reason,
                   DATE_FORMAT(r.approve_time, '%Y-%m-%d %H:%i:%s') AS approve_time,
                   DATE_FORMAT(r.checkin_time, '%Y-%m-%d %H:%i:%s') AS checkin_time,
                   DATE_FORMAT(r.return_time, '%Y-%m-%d %H:%i:%s') AS return_time,
                   DATE_FORMAT(r.create_time, '%Y-%m-%d %H:%i:%s') AS create_time
            FROM reservation r
            JOIN device d ON d.id = r.device_id
            JOIN sys_user u ON u.id = r.user_id
            <where>
                <if test="userId != null">AND r.user_id = #{userId}</if>
                <if test="status != null and status != ''">AND r.status = #{status}</if>
                <if test="date != null">AND r.reserve_date = #{date}</if>
                <if test="keyword != null and keyword != ''">
                    AND (d.name LIKE CONCAT('%', #{keyword}, '%')
                         OR u.real_name LIKE CONCAT('%', #{keyword}, '%')
                         OR r.order_no LIKE CONCAT('%', #{keyword}, '%'))
                </if>
            </where>
            ORDER BY r.create_time DESC, r.id DESC
            </script>
            """)
    IPage<ReservationVO> selectVoPage(IPage<ReservationVO> page,
                                      @Param("userId") Long userId,
                                      @Param("status") String status,
                                      @Param("keyword") String keyword,
                                      @Param("date") LocalDate date);

    /** 预约详情（带设备、预约人信息） */
    @Select("""
            SELECT r.id, r.order_no, r.user_id, u.real_name AS user_name, u.student_no AS user_no,
                   r.device_id, d.name AS device_name, d.code AS device_code, d.location,
                   DATE_FORMAT(r.reserve_date, '%Y-%m-%d') AS reserve_date,
                   DATE_FORMAT(r.start_time, '%H:%i') AS start_time,
                   DATE_FORMAT(r.end_time, '%H:%i') AS end_time,
                   r.purpose, r.attachment, r.status, r.reject_reason,
                   DATE_FORMAT(r.approve_time, '%Y-%m-%d %H:%i:%s') AS approve_time,
                   DATE_FORMAT(r.checkin_time, '%Y-%m-%d %H:%i:%s') AS checkin_time,
                   DATE_FORMAT(r.return_time, '%Y-%m-%d %H:%i:%s') AS return_time,
                   DATE_FORMAT(r.create_time, '%Y-%m-%d %H:%i:%s') AS create_time
            FROM reservation r
            JOIN device d ON d.id = r.device_id
            JOIN sys_user u ON u.id = r.user_id
            WHERE r.id = #{id}
            """)
    ReservationVO selectVoById(@Param("id") Long id);

    /**
     * 某设备某日已被占用的时段（PENDING/APPROVED/USING/OVERDUE 视为占用）
     */
    @Select("""
            SELECT DATE_FORMAT(r.start_time, '%H:%i') AS start_time,
                   DATE_FORMAT(r.end_time, '%H:%i') AS end_time,
                   r.status
            FROM reservation r
            WHERE r.device_id = #{deviceId}
              AND r.reserve_date = #{date}
              AND r.status IN ('PENDING', 'APPROVED', 'USING', 'OVERDUE')
            ORDER BY r.start_time ASC
            """)
    List<ReservationVO> selectOccupied(@Param("deviceId") Long deviceId, @Param("date") LocalDate date);

    /** 今日预约数（排除已取消/已驳回） */
    @Select("""
            SELECT COUNT(*) FROM reservation
            WHERE reserve_date = CURDATE() AND status NOT IN ('CANCELLED', 'REJECTED')
            """)
    long countToday();

    /** 指定状态预约数 */
    @Select("SELECT COUNT(*) FROM reservation WHERE status = #{status}")
    long countByStatus(@Param("status") String status);

    /** 我的指定状态预约数 */
    @Select("SELECT COUNT(*) FROM reservation WHERE user_id = #{userId} AND status = #{status}")
    long countByUserAndStatus(@Param("userId") Long userId, @Param("status") String status);

    /** 我的预约总数 */
    @Select("SELECT COUNT(*) FROM reservation WHERE user_id = #{userId}")
    long countByUser(@Param("userId") Long userId);

    /** 设备被预约次数（删除设备时校验） */
    @Select("SELECT COUNT(*) FROM reservation WHERE device_id = #{deviceId}")
    long countByDevice(@Param("deviceId") Long deviceId);

    /** 近 N 天预约趋势：按创建日期分组 */
    @Select("""
            SELECT DATE_FORMAT(create_time, '%m-%d') AS d, COUNT(*) AS c
            FROM reservation
            WHERE create_time >= #{start}
            GROUP BY DATE_FORMAT(create_time, '%m-%d')
            """)
    List<Map<String, Object>> selectTrend(@Param("start") LocalDateTime start);

    /** 设备使用排行 */
    @Select("""
            SELECT d.name AS name, COUNT(r.id) AS cnt
            FROM device d
            JOIN reservation r ON r.device_id = d.id
            GROUP BY d.id, d.name
            ORDER BY cnt DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> selectDeviceUsage(@Param("limit") int limit);

    /** 预约状态分布 */
    @Select("SELECT status AS s, COUNT(*) AS c FROM reservation GROUP BY status")
    List<Map<String, Object>> selectStatusCount();
}
