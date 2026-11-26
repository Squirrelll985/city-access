package com.example.studentmanagement.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 成绩列表查询参数。 */
@Data
public class ScoreQuery {
    private int page = 1;
    private int size = 10;
    private String keyword;
    private Long courseId;
    private Long classId;
    private String semester;
    private BigDecimal minScore;
    private BigDecimal maxScore;

    private int limit;
    private int offset;

    public void normalize() {
        page = Math.max(page, 1);
        size = size <= 0 ? 10 : Math.min(size, 200);
        offset = (page - 1) * size;
        limit = size;
    }
}
