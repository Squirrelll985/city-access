package com.example.studentmanagement.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学生档案实体。
 * className 为联表查询得到的展示字段，不参与写库。
 */
@Data
public class Student {
    private Long id;
    private String studentNo;
    private String name;
    private String gender;
    private Integer age;
    private String major;
    private Long classId;
    private String className;
    private String phone;
    private String email;
    private LocalDate admissionDate;
    private LocalDate birthday;
    private String status;
    private String address;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
