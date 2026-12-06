package com.example.lifeaccounting.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface StatisticsMapper {
    BigDecimal sumByType(@Param("userId") Long userId, @Param("type") String type, @Param("month") String month);
    List<Map<String, Object>> trend(Long userId);
    List<Map<String, Object>> category(Long userId);
}
