package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * 库存查询、库存流水与预警
 */
@Repository
public class StockDao extends BaseDao {

    /** 库存总览，取自 v_book_stock 视图 */
    public List<Map<String, Object>> stockList(String keyword, String state) {
        StringBuilder sql = new StringBuilder("SELECT * FROM v_book_stock WHERE 1 = 1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (book_name LIKE ? OR isbn LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
        }
        if (state != null && !state.isBlank()) {
            sql.append(" AND stock_state = ?");
            args.add(state);
        }
        sql.append(" ORDER BY stock_qty, book_id");
        return query(sql.toString(), args.toArray());
    }

    /** 库存预警，取自 v_stock_warning 视图 */
    public List<Map<String, Object>> warning() {
        return query("SELECT * FROM v_stock_warning ORDER BY gap_qty DESC");
    }

    /** 库存流水 */
    public List<Map<String, Object>> ledger(String keyword, Integer bookId) {
        StringBuilder sql = new StringBuilder("""
                SELECT l.log_id, l.biz_type, l.biz_no, l.change_qty, l.before_qty, l.after_qty,
                       DATE_FORMAT(l.log_time, '%Y-%m-%d %H:%i') AS log_time_str,
                       b.isbn, b.book_name, u.real_name AS operator_name
                  FROM t_stock_log l
                  JOIN t_textbook b ON l.book_id = b.book_id
                  LEFT JOIN t_user u ON l.operator_id = u.user_id
                 WHERE 1 = 1
                """);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (b.book_name LIKE ? OR l.biz_no LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
        }
        if (bookId != null) {
            sql.append(" AND l.book_id = ?");
            args.add(bookId);
        }
        sql.append(" ORDER BY l.log_time DESC, l.log_id DESC LIMIT 300");
        return query(sql.toString(), args.toArray());
    }
}
