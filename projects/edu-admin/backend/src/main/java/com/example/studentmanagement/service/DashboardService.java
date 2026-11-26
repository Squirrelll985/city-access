package com.example.studentmanagement.service;

import com.example.studentmanagement.dto.NameValue;
import com.example.studentmanagement.dto.ScoreBucket;
import com.example.studentmanagement.dto.TrendRow;
import com.example.studentmanagement.mapper.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 仪表盘聚合统计。 */
@Service
public class DashboardService {

    private final StudentMapper studentMapper;
    private final ClassMapper classMapper;
    private final CourseMapper courseMapper;
    private final ScoreMapper scoreMapper;
    private final DashboardMapper dashboardMapper;
    private final OperationLogMapper logMapper;

    public DashboardService(StudentMapper studentMapper, ClassMapper classMapper,
                            CourseMapper courseMapper, ScoreMapper scoreMapper,
                            DashboardMapper dashboardMapper, OperationLogMapper logMapper) {
        this.studentMapper = studentMapper;
        this.classMapper = classMapper;
        this.courseMapper = courseMapper;
        this.scoreMapper = scoreMapper;
        this.dashboardMapper = dashboardMapper;
        this.logMapper = logMapper;
    }

    public Map<String, Object> overview() {
        long studentCount = studentMapper.countAll();
        long scoreCount = scoreMapper.countAll();
        Double avgScore = scoreMapper.avgAll();
        Long passCount = scoreMapper.passCountAll();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("studentCount", studentCount);
        data.put("classCount", classMapper.countAll());
        data.put("courseCount", courseMapper.countAll());
        data.put("scoreCount", scoreCount);
        data.put("avgScore", avgScore == null ? BigDecimal.ZERO
                : BigDecimal.valueOf(avgScore).setScale(1, RoundingMode.HALF_UP));
        data.put("passRate", scoreCount == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf((passCount == null ? 0 : passCount) * 100.0 / scoreCount)
                .setScale(1, RoundingMode.HALF_UP));

        List<NameValue> trend = new ArrayList<>();
        for (TrendRow row : dashboardMapper.admissionTrend()) {
            trend.add(new NameValue(String.valueOf(row.getY()), row.getC()));
        }
        data.put("admissionTrend", trend);
        data.put("genderDist", dashboardMapper.genderDistribution());
        data.put("majorDist", dashboardMapper.majorDistribution());
        data.put("statusDist", dashboardMapper.statusDistribution());
        data.put("scoreDistribution", ScoreService.fillBuckets(scoreMapper.distributionAll()));
        data.put("topStudents", scoreMapper.ranking(null, 8));
        data.put("recentLogs", logMapper.recent(6));
        return data;
    }
}
