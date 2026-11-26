package com.example.studentmanagement.mapper;

import com.example.studentmanagement.dto.NameValue;
import com.example.studentmanagement.dto.TrendRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 仪表盘统计查询。 */
@Mapper
public interface DashboardMapper {

    @Select("SELECT gender AS name, COUNT(*) AS amount FROM students GROUP BY gender ORDER BY amount DESC")
    List<NameValue> genderDistribution();

    @Select("SELECT major AS name, COUNT(*) AS amount FROM students GROUP BY major ORDER BY amount DESC")
    List<NameValue> majorDistribution();

    @Select("""
            SELECT YEAR(admission_date) AS y, COUNT(*) AS c
            FROM students WHERE admission_date IS NOT NULL
            GROUP BY YEAR(admission_date) ORDER BY YEAR(admission_date)
            """)
    List<TrendRow> admissionTrend();

    @Select("""
            SELECT status AS name, COUNT(*) AS amount
            FROM students WHERE status IS NOT NULL
            GROUP BY status ORDER BY amount DESC
            """)
    List<NameValue> statusDistribution();
}
