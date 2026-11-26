package com.example.studentmanagement.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 操作日志查询参数。 */
@Data
public class LogQuery {
    private int page = 1;
    private int size = 10;
    private String keyword;
    private String module;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFrom;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateTo;

    private int limit;
    private int offset;

    public void normalize() {
        page = Math.max(page, 1);
        size = size <= 0 ? 10 : Math.min(size, 200);
        offset = (page - 1) * size;
        limit = size;
    }
}
