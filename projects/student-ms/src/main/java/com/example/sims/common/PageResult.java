package com.example.sims.common;

import java.util.List;

/**
 * 分页查询结果封装
 *
 * @param <T> 列表元素类型
 */
public class PageResult<T> {

    /** 总记录数 */
    private long total;
    /** 当前页数据 */
    private List<T> list;
    /** 当前页码，从 1 开始 */
    private int page;
    /** 每页条数 */
    private int size;

    public PageResult() {
    }

    public PageResult(long total, List<T> list, int page, int size) {
        this.total = total;
        this.list = list;
        this.page = page;
        this.size = size;
    }

    /** 总页数，供前端渲染分页条使用 */
    public int getPages() {
        if (size <= 0) {
            return 0;
        }
        return (int) ((total + size - 1) / size);
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
