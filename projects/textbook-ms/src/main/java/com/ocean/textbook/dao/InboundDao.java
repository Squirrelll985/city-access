package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 入库单数据访问
 */
@Repository
public class InboundDao extends BaseDao {

    public List<Map<String, Object>> list(String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT i.in_id, i.in_no, i.in_date, i.in_type, i.total_qty, i.total_amount, i.remark,
                       pb.pub_name, p.pur_no, u.real_name AS operator_name,
                       (SELECT COUNT(*) FROM t_inbound_detail d WHERE d.in_id = i.in_id) AS item_count
                  FROM t_inbound i
                  JOIN t_publisher pb ON i.pub_id = pb.pub_id
                  LEFT JOIN t_purchase p ON i.pur_id = p.pur_id
                  JOIN t_user u ON i.operator_id = u.user_id
                 WHERE 1 = 1
                """);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (i.in_no LIKE ? OR pb.pub_name LIKE ? OR p.pur_no LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
            args.add(like(keyword));
        }
        sql.append(" ORDER BY i.in_date DESC, i.in_id DESC");
        return query(sql.toString(), args.toArray());
    }

    public Map<String, Object> find(int inId) {
        return queryOne("""
                SELECT i.*, pb.pub_name, p.pur_no, u.real_name AS operator_name, u.user_name
                  FROM t_inbound i
                  JOIN t_publisher pb ON i.pub_id = pb.pub_id
                  LEFT JOIN t_purchase p ON i.pur_id = p.pur_id
                  JOIN t_user u ON i.operator_id = u.user_id
                 WHERE i.in_id = ?
                """, inId);
    }

    public List<Map<String, Object>> details(int inId) {
        return query("""
                SELECT d.id_id, d.in_qty, d.price, d.in_qty * d.price AS amount, d.location,
                       b.isbn, b.book_name, b.stock_qty
                  FROM t_inbound_detail d
                  JOIN t_textbook b ON d.book_id = b.book_id
                 WHERE d.in_id = ?
                 ORDER BY d.id_id
                """, inId);
    }

    /**
     * 办理入库：生成一张入库单并写入明细
     * 库存数量、到货数量、库存流水由触发器 tg_in_detail_ai 维护
     */
    @Transactional
    public String create(int purId, int pubId, int operatorId, String remark, String location,
                         List<Integer> bookIds, List<Integer> qtys, List<Double> prices) {
        String inNo = nextNo("t_inbound", "in_no", "RK", 2);
        jdbc.update("""
                INSERT INTO t_inbound(in_no, pur_id, pub_id, operator_id, in_date, in_type,
                                      total_qty, total_amount, remark)
                VALUES (?, ?, ?, ?, CURDATE(), '订购入库', 0, 0, ?)
                """, inNo, purId, pubId, operatorId, (remark == null || remark.isBlank()) ? null : remark);
        Integer inId = jdbc.queryForObject("SELECT in_id FROM t_inbound WHERE in_no = ?", Integer.class, inNo);

        for (int i = 0; i < bookIds.size(); i++) {
            if (qtys.get(i) == null || qtys.get(i) <= 0) {
                continue;
            }
            jdbc.update("""
                    INSERT INTO t_inbound_detail(in_id, book_id, in_qty, price, location)
                    VALUES (?, ?, ?, ?, ?)
                    """, inId, bookIds.get(i), qtys.get(i), prices.get(i), location);
        }
        return inNo;
    }

    /** 可直接入库的订购明细（未到货数量大于 0） */
    public List<Map<String, Object>> pendingDetails(int purId) {
        return query("""
                SELECT d.pd_id, d.book_id, b.isbn, b.book_name, b.price,
                       d.pur_qty, d.arrive_qty, d.pur_qty - d.arrive_qty AS left_qty
                  FROM t_purchase_detail d
                  JOIN t_textbook b ON d.book_id = b.book_id
                 WHERE d.pur_id = ? AND d.pur_qty > d.arrive_qty
                 ORDER BY d.pd_id
                """, purId);
    }
}
