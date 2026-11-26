package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 教材订购单数据访问
 */
@Repository
public class PurchaseDao extends BaseDao {

    public List<Map<String, Object>> list(String keyword, String status) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.pur_id, p.pur_no, p.pur_date, p.expect_date, p.total_amount, p.status, p.remark,
                       pb.pub_name, u.real_name AS buyer_name,
                       (SELECT COUNT(*) FROM t_purchase_detail d WHERE d.pur_id = p.pur_id) AS item_count,
                       (SELECT IFNULL(SUM(d.pur_qty), 0) FROM t_purchase_detail d WHERE d.pur_id = p.pur_id) AS total_qty,
                       (SELECT IFNULL(SUM(d.arrive_qty), 0) FROM t_purchase_detail d WHERE d.pur_id = p.pur_id) AS arrive_total
                  FROM t_purchase p
                  JOIN t_publisher pb ON p.pub_id = pb.pub_id
                  JOIN t_user u ON p.buyer_id = u.user_id
                 WHERE 1 = 1
                """);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (p.pur_no LIKE ? OR pb.pub_name LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND p.status = ?");
            args.add(status);
        }
        sql.append(" ORDER BY p.pur_date DESC, p.pur_id DESC");
        return query(sql.toString(), args.toArray());
    }

    public Map<String, Object> find(int purId) {
        return queryOne("""
                SELECT p.*, pb.pub_name, u.real_name AS buyer_name
                  FROM t_purchase p
                  JOIN t_publisher pb ON p.pub_id = pb.pub_id
                  JOIN t_user u ON p.buyer_id = u.user_id
                 WHERE p.pur_id = ?
                """, purId);
    }

    public List<Map<String, Object>> details(int purId) {
        return query("""
                SELECT d.pd_id, d.book_id, d.pur_qty, d.arrive_qty, d.pur_qty - d.arrive_qty AS left_qty,
                       d.price, d.pur_qty * d.price AS amount,
                       b.isbn, b.book_name, b.stock_qty
                  FROM t_purchase_detail d
                  JOIN t_textbook b ON d.book_id = b.book_id
                 WHERE d.pur_id = ?
                 ORDER BY d.pd_id
                """, purId);
    }

    /** 新建订购单（单头 + 多条明细），单号由程序生成 */
    @Transactional
    public String create(int pubId, int buyerId, String expectDate, String remark,
                         List<Integer> bookIds, List<Integer> qtys, List<Double> prices) {
        String purNo = nextNo("t_purchase", "pur_no", "PO", 2);
        jdbc.update("""
                INSERT INTO t_purchase(pur_no, pub_id, buyer_id, pur_date, expect_date, total_amount, status, remark)
                VALUES (?, ?, ?, CURDATE(), ?, 0, '待审核', ?)
                """, purNo, pubId, buyerId, emptyToNull(expectDate), emptyToNull(remark));
        Integer purId = jdbc.queryForObject("SELECT pur_id FROM t_purchase WHERE pur_no = ?", Integer.class, purNo);

        for (int i = 0; i < bookIds.size(); i++) {
            if (qtys.get(i) == null || qtys.get(i) <= 0) {
                continue;
            }
            jdbc.update("""
                    INSERT INTO t_purchase_detail(pur_id, book_id, pur_qty, arrive_qty, price)
                    VALUES (?, ?, ?, 0, ?)
                    """, purId, bookIds.get(i), qtys.get(i), prices.get(i));
        }
        jdbc.update("""
                UPDATE t_purchase p
                   SET p.total_amount = IFNULL((SELECT SUM(pur_qty * price)
                                                  FROM t_purchase_detail WHERE pur_id = p.pur_id), 0)
                 WHERE p.pur_id = ?
                """, purId);
        return purNo;
    }

    /** 追加一条明细 */
    public void addDetail(int purId, int bookId, int qty, double price) {
        jdbc.update("""
                INSERT INTO t_purchase_detail(pur_id, book_id, pur_qty, arrive_qty, price)
                VALUES (?, ?, ?, 0, ?) AS new
                ON DUPLICATE KEY UPDATE pur_qty = t_purchase_detail.pur_qty + new.pur_qty
                """, purId, bookId, qty, price);
        jdbc.update("""
                UPDATE t_purchase p
                   SET p.total_amount = IFNULL((SELECT SUM(pur_qty * price)
                                                  FROM t_purchase_detail WHERE pur_id = p.pur_id), 0)
                 WHERE p.pur_id = ?
                """, purId);
    }

    public void removeDetail(int pdId, int purId) {
        jdbc.update("DELETE FROM t_purchase_detail WHERE pd_id = ? AND arrive_qty = 0", pdId);
        jdbc.update("""
                UPDATE t_purchase p
                   SET p.total_amount = IFNULL((SELECT SUM(pur_qty * price)
                                                  FROM t_purchase_detail WHERE pur_id = p.pur_id), 0)
                 WHERE p.pur_id = ?
                """, purId);
    }

    /** 订购单状态推进：下达或取消 */
    public void setStatus(int purId, String status) {
        update("UPDATE t_purchase SET status = ? WHERE pur_id = ?", status, purId);
    }

    public List<Map<String, Object>> options() {
        return query("""
                SELECT p.pur_id, p.pur_no, p.status, pb.pub_name,
                       (SELECT IFNULL(SUM(d.pur_qty - d.arrive_qty), 0)
                          FROM t_purchase_detail d WHERE d.pur_id = p.pur_id) AS left_qty
                  FROM t_purchase p JOIN t_publisher pb ON p.pub_id = pb.pub_id
                 WHERE p.status IN ('已下达', '部分到货')
                 ORDER BY p.pur_date DESC
                """);
    }

    private Object emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
