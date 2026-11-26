package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.entity.ConsumableRecord;
import com.lab.vo.RecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 耗材出入库 / 领用记录 Mapper
 */
@Mapper
public interface ConsumableRecordMapper extends BaseMapper<ConsumableRecord> {

    /** 记录分页（带耗材名称、单位、申请人姓名） */
    @Select("""
            <script>
            SELECT r.id, r.consumable_id, c.name AS consumable_name, c.spec, c.unit,
                   r.user_id, u.real_name AS user_name, r.quantity, r.type, r.status,
                   r.remark, r.audit_remark, r.approve_time, r.create_time
            FROM consumable_record r
            JOIN consumable c ON c.id = r.consumable_id
            JOIN sys_user u ON u.id = r.user_id
            <where>
                <if test="userId != null">AND r.user_id = #{userId}</if>
                <if test="status != null and status != ''">AND r.status = #{status}</if>
                <if test="type != null and type != ''">AND r.type = #{type}</if>
                <if test="keyword != null and keyword != ''">
                    AND (c.name LIKE CONCAT('%', #{keyword}, '%')
                         OR u.real_name LIKE CONCAT('%', #{keyword}, '%')
                         OR u.student_no LIKE CONCAT('%', #{keyword}, '%'))
                </if>
            </where>
            ORDER BY r.create_time DESC, r.id DESC
            </script>
            """)
    IPage<RecordVO> selectVoPage(IPage<RecordVO> page,
                                 @Param("userId") Long userId,
                                 @Param("status") String status,
                                 @Param("type") String type,
                                 @Param("keyword") String keyword);

    /** 记录详情 */
    @Select("""
            SELECT r.id, r.consumable_id, c.name AS consumable_name, c.spec, c.unit,
                   r.user_id, u.real_name AS user_name, r.quantity, r.type, r.status,
                   r.remark, r.audit_remark, r.approve_time, r.create_time
            FROM consumable_record r
            JOIN consumable c ON c.id = r.consumable_id
            JOIN sys_user u ON u.id = r.user_id
            WHERE r.id = #{id}
            """)
    RecordVO selectVoById(@Param("id") Long id);
}
