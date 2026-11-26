package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 教材出库单数据访问
 */
@Repository
public class OutboundDao extends BaseDao {

    public List<Map<String, Object>> list(String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT o.out_id, o.out_no, o.out_date, o.out_type, o.total_qty, o.total_amount, o.remark,
                       r.req_no, c.class_name, d.dept_name, u.real_name AS operator_name,
                       (SELECT COUNT(*) FROM t_outbound_detail x WHERE x.out_id = o.out_id) AS item_count
                  FROM t_outbound o
                  LEFT JOIN t_requisition r ON o.req_id = r.req_id
                  LEFT JOIN t_class c ON r.class_id = c.class_id
                  LEFT JOIN t_dept d ON c.dept_id = d.dept_id
                  JOIN t_user u ON o.operator_id = u.user_id
                 WHERE 1 = 1
                """);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (o.out_no LIKE ? OR r.req_no LIKE ? OR c.class_name LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
            args.add(like(keyword));
        }
        sql.append(" ORDER BY o.out_date DESC, o.out_id DESC");
        return query(sql.toString(), args.toArray());
    }

    public Map<String, Object> find(int outId) {
        return queryOne("""
                SELECT o.*, r.req_no, c.class_name, d.dept_name, u.real_name AS operator_name
                  FROM t_outbound o
                  LEFT JOIN t_requisition r ON o.req_id = r.req_id
                  LEFT JOIN t_class c ON r.class_id = c.class_id
                  LEFT JOIN t_dept d ON c.dept_id = d.dept_id
                  JOIN t_user u ON o.operator_id = u.user_id
                 WHERE o.out_id = ?
                """, outId);
    }

    public List<Map<String, Object>> details(int outId) {
        return query("""
                SELECT d.od_id, d.out_qty, d.price, d.out_qty * d.price AS amount,
                       b.isbn, b.book_name, b.stock_qty
                  FROM t_outbound_detail d
                  JOIN t_textbook b ON d.book_id = b.book_id
                 WHERE d.out_id = ?
                 ORDER BY d.od_id
                """, outId);
    }

    /**
     * 依据已审核的领用单发放教材
     * 出库明细插入时由触发器校验库存并扣减，库存不足会抛出异常并整体回滚
     */
    @Transactional
    public String issue(int reqId, int operatorId) {
        String outNo = nextNo("t_outbound", "out_no", "CK", 2);
        jdbc.update("""
                INSERT INTO t_outbound(out_no, req_id, operator_id, out_date, out_type,
                                       total_qty, total_amount, remark)
                VALUES (?, ?, ?, CURDATE(), '领用出库', 0, 0, NULL)
                """, outNo, reqId, operatorId);
        Integer outId = jdbc.queryForObject("SELECT out_id FROM t_outbound WHERE out_no = ?",
                Integer.class, outNo);

        jdbc.update("""
                INSERT INTO t_outbound_detail(out_id, book_id, out_qty, price)
                SELECT ?, book_id, apply_qty, price
                  FROM t_requisition_detail
                 WHERE req_id = ?
                 ORDER BY book_id
                """, outId, reqId);

        jdbc.update("""
                UPDATE t_requisition
                   SET status = '已发放', issuer_id = ?, issue_date = CURDATE()
                 WHERE req_id = ? AND status = '已审核'
                """, operatorId, reqId);
        return outNo;
    }
}
