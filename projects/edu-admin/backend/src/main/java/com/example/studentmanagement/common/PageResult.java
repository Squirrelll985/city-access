package com.example.studentmanagement.common;

import lombok.Data;

import java.util.List;

/** 通用分页结果。 */
@Data
public class PageResult<T> {
    private List<T> records;
    private long total;
    private int page;
    private int size;
    private long pages;

    public static <T> PageResult<T> of(List<T> records, long total, int page, int size) {
        PageResult<T> result = new PageResult<>();
        result.records = records;
        result.total = total;
        result.page = page;
        result.size = size;
        result.pages = size <= 0 ? 0 : (total + size - 1) / size;
        return result;
    }
}
