package com.example.studentmanagement.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 学生成绩排名行。 */
@Data
public class RankingRow {
    private Long studentId;
    private String studentNo;
    private String name;
    private String className;
    private Long courseCount;
    private BigDecimal totalScore;
    private BigDecimal avgScore;
    private BigDecimal gpa;
}
