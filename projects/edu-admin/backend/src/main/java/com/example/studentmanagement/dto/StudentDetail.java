package com.example.studentmanagement.dto;

import com.example.studentmanagement.entity.Score;
import com.example.studentmanagement.entity.Student;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 学生详情（含成绩单与绩点）。 */
@Data
public class StudentDetail {
    private Student student;
    private List<Score> scores;
    private BigDecimal avgScore;
    private BigDecimal totalCredit;
    private BigDecimal passedCredit;
    private BigDecimal gpa;
    private int courseCount;
}
