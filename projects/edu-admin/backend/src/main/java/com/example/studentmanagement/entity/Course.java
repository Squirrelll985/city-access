package com.example.studentmanagement.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 课程。scoreCount 为统计字段。 */
@Data
public class Course {
    private Long id;
    private String courseNo;
    private String courseName;
    private BigDecimal credit;
    private Integer hours;
    private String teacher;
    private String semester;
    private String courseType;
    private LocalDateTime createdAt;
    private Long scoreCount;
}
