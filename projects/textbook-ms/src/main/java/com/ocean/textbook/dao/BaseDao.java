package com.ocean.textbook.dao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

/**
 * 数据访问层基类，统一持有 JdbcTemplate
 */
public abstract class BaseDao {

    @Autowired
    protected JdbcTemplate jdbc;

    /** 组装模糊查询条件 */
    protected String like(String keyword) {
        return "%" + (keyword == null ? "" : keyword.trim()) + "%";
    }

    public List<Map<String, Object>> query(String sql, Object... args) {
        return jdbc.queryForList(sql, args);
    }

    public Map<String, Object> queryOne(String sql, Object... args) {
        List<Map<String, Object>> list = jdbc.queryForList(sql, args);
        return list.isEmpty() ? null : list.get(0);
    }

    public int update(String sql, Object... args) {
        return jdbc.update(sql, args);
    }

    /** 生成业务单号，如 PO202511190001 */
    public String nextNo(String table, String column, String prefix, int prefixLength) {
        Integer seq = jdbc.queryForObject(
                "SELECT IFNULL(MAX(CAST(SUBSTRING(" + column + ", " + (prefixLength + 9)
                        + ") AS UNSIGNED)), 0) + 1 FROM " + table,
                Integer.class);
        return prefix + java.time.LocalDate.now()
                .format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                + String.format("%04d", seq == null ? 1 : seq);
    }
}
