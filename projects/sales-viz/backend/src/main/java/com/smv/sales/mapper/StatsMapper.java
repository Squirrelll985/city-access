package com.smv.sales.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 统计报表数据访问层
 */
@Mapper
public interface StatsMapper {

    Map<String, Object> selectOverview();

    Map<String, Object> selectYesterday();

    List<Map<String, Object>> selectSalesTrend(@Param("days") int days);

    List<Map<String, Object>> selectCategorySales();

    List<Map<String, Object>> selectTopProducts(@Param("limit") int limit);

    List<Map<String, Object>> selectOrderStatus();

    List<Map<String, Object>> selectPayType();

    List<Map<String, Object>> selectHourly();

    List<Map<String, Object>> selectMemberGrowth(@Param("months") int months);

    List<Map<String, Object>> selectStockWarn(@Param("limit") int limit);
}
