package com.example.studentmanagement.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 学生列表的多条件查询参数。 */
@Data
public class StudentQuery {
    private int page = 1;
    private int size = 10;
    private String keyword;
    private String gender;
    private String major;
    private Long classId;
    private String status;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate admissionFrom;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate admissionTo;
    private String sortBy = "id";
    private String sortOrder = "desc";

    /** 由 service 计算，供 SQL 分页使用。 */
    private int limit;
    private int offset;

    public void normalize() {
        page = Math.max(page, 1);
        size = size <= 0 ? 10 : Math.min(size, 200);
        offset = (page - 1) * size;
        limit = size;
    }

    /** 排序字段白名单，避免 SQL 注入。 */
    public String getOrderBy() {
        String column = switch (sortBy == null ? "" : sortBy) {
            case "studentNo" -> "s.student_no";
            case "name" -> "s.name";
            case "age" -> "s.age";
            case "major" -> "s.major";
            case "className" -> "c.class_name";
            case "admissionDate" -> "s.admission_date";
            case "createdAt" -> "s.created_at";
            default -> "s.id";
        };
        return column + ("asc".equalsIgnoreCase(sortOrder) ? " ASC" : " DESC");
    }
}
