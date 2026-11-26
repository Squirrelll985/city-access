package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.entity.Device;
import com.lab.vo.DeviceVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 设备 Mapper（分页/详情联表查询分类名称，统计用注解 SQL）
 */
@Mapper
public interface DeviceMapper extends BaseMapper<Device> {

    /** 设备分页（带分类名称，条件：关键字/分类/状态） */
    @Select("""
            <script>
            SELECT d.id, d.code, d.name, d.category_id, c.name AS category_name,
                   d.location, d.image, d.description, d.status, d.need_approve,
                   d.max_hours, d.create_time
            FROM device d
            LEFT JOIN device_category c ON c.id = d.category_id
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (d.name LIKE CONCAT('%', #{keyword}, '%')
                         OR d.code LIKE CONCAT('%', #{keyword}, '%')
                         OR d.location LIKE CONCAT('%', #{keyword}, '%'))
                </if>
                <if test="categoryId != null">AND d.category_id = #{categoryId}</if>
                <if test="status != null and status != ''">AND d.status = #{status}</if>
            </where>
            ORDER BY d.id ASC
            </script>
            """)
    IPage<DeviceVO> selectVoPage(IPage<DeviceVO> page,
                                 @Param("keyword") String keyword,
                                 @Param("categoryId") Long categoryId,
                                 @Param("status") String status);

    /** 设备详情（带分类名称） */
    @Select("""
            SELECT d.id, d.code, d.name, d.category_id, c.name AS category_name,
                   d.location, d.image, d.description, d.status, d.need_approve,
                   d.max_hours, d.create_time
            FROM device d
            LEFT JOIN device_category c ON c.id = d.category_id
            WHERE d.id = #{id}
            """)
    DeviceVO selectVoById(@Param("id") Long id);

    /** 分类下设备数量（删除分类时校验） */
    @Select("SELECT COUNT(*) FROM device WHERE category_id = #{categoryId}")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    /** 各分类设备数量：用于统计饼图 */
    @Select("""
            SELECT c.name AS name, COUNT(d.id) AS cnt
            FROM device_category c
            LEFT JOIN device d ON d.category_id = c.id
            GROUP BY c.id, c.name
            ORDER BY c.sort ASC
            """)
    List<Map<String, Object>> selectCategoryCount();
}
