package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.entity.ReplenishmentPlan;
import com.supermarket.forecast.vo.PlanVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReplenishmentPlanMapper extends BaseMapper<ReplenishmentPlan> {

    @Select("<script>"
            + "SELECT r.*, p.product_name, p.product_code, p.unit, p.spec, s.store_name "
            + "FROM replenishment_plan r JOIN product p ON r.product_id = p.id JOIN store s ON r.store_id = s.id "
            + "<where>"
            + "<if test='storeId != null'> AND r.store_id = #{storeId}</if>"
            + "<if test='status != null and status != \"\"'> AND r.status = #{status}</if>"
            + "</where> ORDER BY r.create_time DESC, r.suggest_qty DESC"
            + "</script>")
    Page<PlanVO> selectPlanPage(Page<PlanVO> page,
                                @Param("storeId") Long storeId,
                                @Param("status") String status);

    @Select("SELECT COUNT(*) FROM replenishment_plan WHERE store_id = #{storeId} AND status = 'PENDING'")
    int countPending(@Param("storeId") Long storeId);

    @Select("SELECT IFNULL(SUM(order_amount), 0) FROM replenishment_plan WHERE store_id = #{storeId} AND status = 'PENDING'")
    java.math.BigDecimal sumPendingAmount(@Param("storeId") Long storeId);

    @Delete("DELETE FROM replenishment_plan WHERE store_id = #{storeId} AND status = 'PENDING'")
    int deletePending(@Param("storeId") Long storeId);

    @Select("SELECT s.store_name AS name, COUNT(*) AS cnt, SUM(r.suggest_qty) AS qty FROM replenishment_plan r "
            + "JOIN store s ON r.store_id = s.id WHERE r.status = 'PENDING' GROUP BY s.id, s.store_name")
    List<Map<String, Object>> countGroupByStore();
}
