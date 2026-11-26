package com.readingnotes.common;

import lombok.Getter;

import java.util.List;

/**
 * 分页响应结构。
 */
@Getter
public class PageResult<T> {

    private final List<T> list;
    private final long total;
    private final int page;
    private final int size;
    private final int pages;
    private final boolean hasNext;

    public PageResult(List<T> list, long total, int page, int size) {
        this.list = list;
        this.total = total;
        this.page = page;
        this.size = size;
        this.pages = size <= 0 ? 0 : (int) ((total + size - 1) / size);
        this.hasNext = page < this.pages;
    }

    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        return new PageResult<>(list, total, page, size);
    }
}
