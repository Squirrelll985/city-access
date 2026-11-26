package com.bs.util;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 通用分页模型。各模块的列表查询统一返回该对象，由 pager.jsp 渲染分页条。
 *
 * @param <T> 列表元素类型
 */
public class PageBean<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 默认每页记录数 */
    public static final int DEFAULT_PAGE_SIZE = 10;

    /** 当前页码，从 1 开始 */
    private int pageNo;
    /** 每页记录数 */
    private int pageSize;
    /** 总记录数 */
    private int total;
    /** 当前页数据 */
    private List<T> list = new ArrayList<T>();

    public PageBean(int pageNo, int pageSize, int total, List<T> list) {
        this.pageSize = pageSize <= 0 ? DEFAULT_PAGE_SIZE : pageSize;
        this.total = Math.max(total, 0);
        int totalPages = getTotalPages();
        if (pageNo < 1) {
            pageNo = 1;
        }
        if (totalPages > 0 && pageNo > totalPages) {
            pageNo = totalPages;
        }
        this.pageNo = pageNo;
        if (list != null) {
            this.list = list;
        }
    }

    /** 创建空分页对象，用于异常场景 */
    public static <T> PageBean<T> empty() {
        return new PageBean<T>(1, DEFAULT_PAGE_SIZE, 0, new ArrayList<T>());
    }

    public int getPageNo() {
        return pageNo;
    }

    public void setPageNo(int pageNo) {
        this.pageNo = pageNo;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    /** 总页数，至少为 1 便于页面显示 */
    public int getTotalPages() {
        if (total <= 0) {
            return 1;
        }
        return (total + pageSize - 1) / pageSize;
    }

    /** 当前页第一条记录的下标，用于 SQL LIMIT */
    public int getStartIndex() {
        return (pageNo - 1) * pageSize;
    }

    public boolean isHasPrev() {
        return pageNo > 1;
    }

    public boolean isHasNext() {
        return pageNo < getTotalPages();
    }

    public int getPrevPage() {
        return isHasPrev() ? pageNo - 1 : 1;
    }

    public int getNextPage() {
        return isHasNext() ? pageNo + 1 : getTotalPages();
    }

    /** 页码条起始页，保证一次最多显示 5 个页码 */
    public int getStartPage() {
        int start = pageNo - 2;
        if (start < 1) {
            start = 1;
        }
        int end = start + 4;
        if (end > getTotalPages()) {
            start = Math.max(1, getTotalPages() - 4);
        }
        return start;
    }

    /** 页码条结束页 */
    public int getEndPage() {
        return Math.min(getTotalPages(), getStartPage() + 4);
    }
}
