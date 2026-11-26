package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 教材领用单数据访问
 */
@Repository
public class RequisitionDao extends BaseDao {

    public List<Map<String, Object>> list(String keyword, String status) {
        StringBuilder sql = new StringBuilder("""
                SELECT r.req_id, r.req_no, r.term, r.applicant, r.apply_date, r.total_qty, r.total_amount,
                       r.status, r.audit_date, r.issue_date,
                       c.class_name, d.dept_name,
                       au.real_name AS auditor_name, iu.real_name AS issuer_name
                  FROM t_requisition r
                  JOIN t_class c ON r.class_id = c.class_id
                  JOIN t_dept d ON c.dept_id = d.dept_id
                  LEFT JOIN t_user au ON r.auditor_id = au.user_id
                  LEFT JOIN t_user iu ON r.issuer_id = iu.user_id
                 WHERE 1 = 1
                """);
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (r.req_no LIKE ? OR c.class_name LIKE ? OR r.applicant LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
            args.add(like(keyword));
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ?");
            args.add(status);
        }
        sql.append(" ORDER BY r.apply_date DESC, r.req_id DESC");
        return query(sql.toString(), args.toArray());
    }

    public Map<String, Object> find(int reqId) {
        return queryOne("""
                SELECT r.*, c.class_name, d.dept_name, c.stu_count,
                       au.real_name AS auditor_name, iu.real_name AS issuer_name
                  FROM t_requisition r
                  JOIN t_class c ON r.class_id = c.class_id
                  JOIN t_dept d ON c.dept_id = d.dept_id
                  LEFT JOIN t_user au ON r.auditor_id = au.user_id
                  LEFT JOIN t_user iu ON r.issuer_id = iu.user_id
                 WHERE r.req_id = ?
                """, reqId);
    }

    public List<Map<String, Object>> details(int reqId) {
        return query("""
                SELECT d.rd_id, d.apply_qty, d.issue_qty, d.price, d.apply_qty * d.price AS amount,
                       b.isbn, b.book_name, b.stock_qty
                  FROM t_requisition_detail d
                  JOIN t_textbook b ON d.book_id = b.book_id
                 WHERE d.req_id = ?
                 ORDER BY d.rd_id
                """, reqId);
    }

    /** 新建领用单 */
    @Transactional
    public String create(int classId, String applicant, String term, String remark,
                         List<Integer> bookIds, List<Integer> qtys, List<Double> prices) {
        String reqNo = nextNo("t_requisition", "req_no", "LY", 2);
        jdbc.update("""
                INSERT INTO t_requisition(req_no, class_id, applicant, apply_date, term,
                                          total_qty, total_amount, status, remark)
                VALUES (?, ?, ?, CURDATE(), ?, 0, 0, '待审核', ?)
                """, reqNo, classId, applicant, term, (remark == null || remark.isBlank()) ? null : remark);
        Integer reqId = jdbc.queryForObject("SELECT req_id FROM t_requisition WHERE req_no = ?",
                Integer.class, reqNo);

        for (int i = 0; i < bookIds.size(); i++) {
            if (qtys.get(i) == null || qtys.get(i) <= 0) {
                continue;
            }
            jdbc.update("""
                    INSERT INTO t_requisition_detail(req_id, book_id, apply_qty, issue_qty, price)
                    VALUES (?, ?, ?, 0, ?)
                    """, reqId, bookIds.get(i), qtys.get(i), prices.get(i));
        }
        jdbc.update("""
                UPDATE t_requisition r
                   SET r.total_qty = IFNULL((SELECT SUM(apply_qty)
                                               FROM t_requisition_detail WHERE req_id = r.req_id), 0),
                       r.total_amount = IFNULL((SELECT SUM(apply_qty * price)
                                                  FROM t_requisition_detail WHERE req_id = r.req_id), 0)
                 WHERE r.req_id = ?
                """, reqId);
        return reqNo;
    }

    /** 审核领用单，pass 为 true 通过，false 驳回 */
    public void audit(int reqId, boolean pass, int auditorId) {
        update("""
                UPDATE t_requisition
                   SET status = ?, auditor_id = ?, audit_date = CURDATE()
                 WHERE req_id = ? AND status = '待审核'
                """, pass ? "已审核" : "已驳回", auditorId, reqId);
    }

    public List<Map<String, Object>> classOptions() {
        return query("""
                SELECT c.class_id, c.class_name, c.stu_count, d.dept_name
                  FROM t_class c JOIN t_dept d ON c.dept_id = d.dept_id
                 ORDER BY c.class_id
                """);
    }

    /** 待发放的领用单 */
    public List<Map<String, Object>> waitingIssue() {
        return query("""
                SELECT r.req_id, r.req_no, r.term, r.applicant, r.apply_date, r.total_qty,
                       c.class_name, d.dept_name,
                       (SELECT COUNT(*) FROM t_requisition_detail x WHERE x.req_id = r.req_id) AS item_count
                  FROM t_requisition r
                  JOIN t_class c ON r.class_id = c.class_id
                  JOIN t_dept d ON c.dept_id = d.dept_id
                 WHERE r.status = '已审核'
                 ORDER BY r.apply_date
                """);
    }
}
