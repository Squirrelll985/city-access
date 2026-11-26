package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.entity.AlertRecord;
import com.supermarket.forecast.vo.AlertVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface AlertRecordMapper extends BaseMapper<AlertRecord> {

    @Select("<script>"
            + "SELECT a.*, p.product_name, p.product_code, s.store_name, "
            + "IFNULL(i.stock_qty, 0) AS stock_qty, IFNULL(i.reorder_point, 0) AS reorder_point "
            + "FROM alert_record a JOIN product p ON a.product_id = p.id JOIN store s ON a.store_id = s.id "
            + "LEFT JOIN inventory i ON i.store_id = a.store_id AND i.product_id = a.product_id "
            + "<where>"
            + "<if test='storeId != null'> AND a.store_id = #{storeId}</if>"
            + "<if test='alertType != null and alertType != \"\"'> AND a.alert_type = #{alertType}</if>"
            + "<if test='status != null'> AND a.status = #{status}</if>"
            + "</where> ORDER BY a.status ASC, a.create_time DESC"
            + "</script>")
    Page<AlertVO> selectAlertPage(Page<AlertVO> page,
                                  @Param("storeId") Long storeId,
                                  @Param("alertType") String alertType,
                                  @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM alert_record WHERE store_id = #{storeId} AND status = 0")
    int countUnhandled(@Param("storeId") Long storeId);

    @Select("SELECT alert_type AS type, COUNT(*) AS cnt FROM alert_record "
            + "WHERE store_id = #{storeId} AND status = 0 GROUP BY alert_type")
    List<Map<String, Object>> countByType(@Param("storeId") Long storeId);

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS cnt FROM alert_record "
            + "WHERE store_id = #{storeId} AND create_time >= #{start} "
            + "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') ORDER BY day")
    List<Map<String, Object>> countByDay(@Param("storeId") Long storeId, @Param("start") String start);
}
