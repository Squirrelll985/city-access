package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * 统计查询与首页看板数据
 */
@Repository
public class StatDao extends BaseDao {

    /** 首页统计卡片数据 */
    public Map<String, Object> dashboard() {
        return queryOne("""
                SELECT (SELECT COUNT(*) FROM t_textbook WHERE status = 1)                     AS bookKinds,
                       (SELECT IFNULL(SUM(stock_qty), 0) FROM t_textbook)                     AS stockTotal,
                       (SELECT IFNULL(SUM(stock_qty * price), 0) FROM t_textbook)             AS stockAmount,
                       (SELECT COUNT(*) FROM t_purchase WHERE status IN ('待审核', '已下达', '部分到货')) AS openPurchase,
                       (SELECT COUNT(*) FROM t_requisition WHERE status = '待审核')           AS waitAudit,
                       (SELECT COUNT(*) FROM t_requisition WHERE status = '已审核')           AS waitIssue,
                       (SELECT COUNT(*) FROM t_textbook WHERE stock_qty < min_qty)            AS warningKinds,
                       (SELECT IFNULL(SUM(in_qty), 0) FROM t_inbound_detail)                  AS totalIn,
                       (SELECT IFNULL(SUM(out_qty), 0) FROM t_outbound_detail)                AS totalOut
                """);
    }

    /** 最近入库记录 */
    public List<Map<String, Object>> recentInbound(int limit) {
        return query("""
                SELECT i.in_no, i.in_date, pb.pub_name, u.real_name AS operator_name, i.total_qty
                  FROM t_inbound i
                  JOIN t_publisher pb ON i.pub_id = pb.pub_id
                  JOIN t_user u ON i.operator_id = u.user_id
                 ORDER BY i.in_date DESC, i.in_id DESC LIMIT ?
                """, limit);
    }

    /** 最近发放记录 */
    public List<Map<String, Object>> recentOutbound(int limit) {
        return query("""
                SELECT o.out_no, o.out_date, c.class_name, u.real_name AS operator_name, o.total_qty
                  FROM t_outbound o
                  LEFT JOIN t_requisition r ON o.req_id = r.req_id
                  LEFT JOIN t_class c ON r.class_id = c.class_id
                  JOIN t_user u ON o.operator_id = u.user_id
                 ORDER BY o.out_date DESC, o.out_id DESC LIMIT ?
                """, limit);
    }

    /** 发放量前五的教材 */
    public List<Map<String, Object>> topBooks() {
        return query("""
                SELECT b.book_name, SUM(d.out_qty) AS qty
                  FROM t_outbound_detail d
                  JOIN t_textbook b ON d.book_id = b.book_id
                 GROUP BY b.book_id, b.book_name
                 ORDER BY qty DESC LIMIT 5
                """);
    }

    /** 调用存储过程 sp_stat_book_qty 统计各教材订购、到货、发放数量 */
    public List<Map<String, Object>> bookQtyStat(String start, String end) {
        return jdbc.query("CALL sp_stat_book_qty(?, ?)", (rs, i) -> {
            Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("isbn", rs.getString("书号"));
            row.put("book_name", rs.getString("教材名称"));
            row.put("pub_name", rs.getString("出版社"));
            row.put("pur_qty", rs.getInt("订购数量"));
            row.put("in_qty", rs.getInt("到货数量"));
            row.put("out_qty", rs.getInt("发放数量"));
            row.put("stock_qty", rs.getInt("当前库存"));
            return row;
        }, start, end);
    }

    /** 调用存储过程 sp_dept_cost_stat 统计院系领用情况 */
    public List<Map<String, Object>> deptStat(String term) {
        return jdbc.query("CALL sp_dept_cost_stat(?)", (rs, i) -> {
            Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("dept_name", rs.getString("院系名称"));
            row.put("req_count", rs.getInt("领用单数"));
            row.put("issue_qty", rs.getInt("发放册数"));
            row.put("issue_amount", rs.getBigDecimal("领用金额"));
            row.put("avg_price", rs.getBigDecimal("生均单价"));
            return row;
        }, term);
    }

    /** 调用存储过程 sp_class_history 查询班级领用历史 */
    public List<Map<String, Object>> classHistory(String className) {
        return jdbc.query("CALL sp_class_history(?)", (rs, i) -> {
            Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("req_no", rs.getString("领用单号"));
            row.put("term", rs.getString("使用学期"));
            row.put("apply_date", rs.getDate("申请日期"));
            row.put("status", rs.getString("单据状态"));
            row.put("apply_qty", rs.getInt("申请册数"));
            row.put("issue_qty", rs.getInt("实发册数"));
            row.put("amount", rs.getBigDecimal("领用金额"));
            return row;
        }, className);
    }

    /** 订购到货进度，取自 v_purchase_progress 视图 */
    public List<Map<String, Object>> purchaseProgress() {
        return query("""
                SELECT * FROM v_purchase_progress
                 ORDER BY pur_no, book_name
                """);
    }

    /** 院系领用汇总视图 */
    public List<Map<String, Object>> deptIssueView() {
        return query("SELECT * FROM v_dept_issue_stat ORDER BY issue_amount DESC");
    }

    /** 学期下拉框 */
    public List<String> terms() {
        return jdbc.queryForList("SELECT DISTINCT term FROM t_requisition ORDER BY term DESC", String.class);
    }
}
