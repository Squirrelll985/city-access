package com.smv.sales.common;

import lombok.Data;

import java.util.List;

/**
 * 分页返回结构
 */
@Data
public class PageResult<T> {

    private long total;
    private List<T> records;

    public PageResult() {
    }

    public PageResult(long total, List<T> records) {
        this.total = total;
        this.records = records;
    }
}
