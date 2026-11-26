package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.VisitLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface VisitLogMapper extends BaseMapper<VisitLog> {

    /**
     * 按天统计访问量与独立 IP 数。
     */
    @Select("SELECT DATE_FORMAT(visit_time, '%Y-%m-%d') AS day, COUNT(*) AS views, "
            + "COUNT(DISTINCT ip) AS uv FROM t_visit_log WHERE visit_time >= #{start} "
            + "GROUP BY DATE_FORMAT(visit_time, '%Y-%m-%d') ORDER BY day")
    List<Map<String, Object>> selectDailyTrend(@Param("start") LocalDateTime start);

    /**
     * 统计某天的访问量。
     */
    @Select("SELECT COUNT(*) FROM t_visit_log WHERE visit_time >= #{start} AND visit_time < #{end}")
    long countBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 统计某天去重后的访客数。
     */
    @Select("SELECT COUNT(DISTINCT ip) FROM t_visit_log WHERE visit_time >= #{start} AND visit_time < #{end}")
    long countDistinctIpBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
