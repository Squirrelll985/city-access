package com.supermarket.forecast.common;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 分页结果封装，页面端直接遍历 rows 渲染表格。
 */
@Data
public class PageData<T> {

    private List<T> rows = new ArrayList<>();
    private long total;
    private long pageNum;
    private long pageSize;
    private long pages;

    public static <T> PageData<T> of(com.baomidou.mybatisplus.extension.plugins.pagination.Page<T> page) {
        PageData<T> data = new PageData<>();
        data.setRows(page.getRecords());
        data.setTotal(page.getTotal());
        data.setPageNum(page.getCurrent());
        data.setPageSize(page.getSize());
        data.setPages(page.getPages());
        return data;
    }
}
