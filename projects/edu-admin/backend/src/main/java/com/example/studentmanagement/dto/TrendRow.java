package com.example.studentmanagement.dto;

import lombok.Data;

/** 入学年份趋势的中间行（字段名短，便于跨数据库映射）。 */
@Data
public class TrendRow {
    private Integer y;
    private Long c;
}
