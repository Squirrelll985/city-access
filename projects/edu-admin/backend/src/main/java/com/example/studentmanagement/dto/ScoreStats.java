package com.example.studentmanagement.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 单门课程的成绩统计。 */
@Data
public class ScoreStats {
    private Long total;
    private BigDecimal avgScore;
    private BigDecimal maxScore;
    private BigDecimal minScore;
    private Long passCount;
    private BigDecimal passRate;
    private String courseName;
}
