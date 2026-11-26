package com.example.studentmanagement.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 班级。studentCount 为统计字段。 */
@Data
public class SchoolClass {
    private Long id;
    private String classNo;
    private String className;
    private Integer gradeYear;
    private String major;
    private String headTeacher;
    private String remark;
    private LocalDateTime createdAt;
    private Long studentCount;
}
