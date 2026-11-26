package com.example.studentmanagement.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 成绩记录。studentName / courseName 等为联表查询展示字段。
 * grade 为按分数计算出的等级，不落库。
 */
@Data
public class Score {
    private Long id;
    private Long studentId;
    private String studentNo;
    private String studentName;
    private Long classId;
    private String className;
    private Long courseId;
    private String courseNo;
    private String courseName;
    private BigDecimal credit;
    private String semester;
    private BigDecimal score;
    private LocalDate examDate;
    private String remark;
    private LocalDateTime createdAt;

    public String getGrade() {
        if (score == null) return "";
        double s = score.doubleValue();
        if (s >= 90) return "优秀";
        if (s >= 80) return "良好";
        if (s >= 70) return "中等";
        if (s >= 60) return "及格";
        return "不及格";
    }
}
