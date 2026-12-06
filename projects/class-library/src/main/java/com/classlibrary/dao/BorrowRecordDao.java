package com.classlibrary.dao;

import com.classlibrary.model.BorrowRecord;
import com.classlibrary.util.DBUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 借阅记录数据访问层
 */
public class BorrowRecordDao {

    private static final String BASE_SELECT =
            "SELECT r.id, r.student_id, r.book_id, s.name AS student_name, b.book_name, " +
            "r.borrow_date, r.due_date, r.return_date, r.status, r.created_at " +
            "FROM borrow_records r " +
            "JOIN students s ON r.student_id = s.id " +
            "JOIN books b ON r.book_id = b.id ";

    /**
     * 查询所有借阅记录
     */
    public List<BorrowRecord> findAll() throws SQLException {
        return queryList(BASE_SELECT + "ORDER BY r.id DESC");
    }

    /**
     * 查询借阅中的记录
     */
    public List<BorrowRecord> findBorrowing() throws SQLException {
        return queryList(BASE_SELECT + "WHERE r.status = '借阅中' ORDER BY r.id DESC");
    }

    /**
     * 查询超期未还记录（状态为已超期，或借阅中但已超过应还日期）
     */
    public List<BorrowRecord> findOverdue() throws SQLException {
        String sql = BASE_SELECT +
                "WHERE (r.status = '已超期') OR (r.status = '借阅中' AND r.due_date < CURDATE()) " +
                "ORDER BY r.due_date ASC";
        return queryList(sql);
    }

    /**
     * 根据 ID 查询借阅记录
     */
    public BorrowRecord findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
            return null;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 添加借阅记录
     */
    public int insert(BorrowRecord record) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try {
            return insert(conn, record);
        } finally {
            DBUtil.close(conn);
        }
    }

    /**
     * 添加借阅记录（事务内调用）
     */
    public int insert(Connection conn, BorrowRecord record) throws SQLException {
        String sql = "INSERT INTO borrow_records (student_id, book_id, borrow_date, due_date, status) " +
                "VALUES (?, ?, ?, ?, ?)";
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, record.getStudentId());
            ps.setInt(2, record.getBookId());
            ps.setDate(3, Date.valueOf(record.getBorrowDate()));
            ps.setDate(4, Date.valueOf(record.getDueDate()));
            ps.setString(5, record.getStatus());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } finally {
            DBUtil.close(rs, ps);
        }
    }

    /**
     * 还书：更新借阅记录
     */
    public boolean returnBook(int recordId, LocalDate returnDate) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try {
            return returnBook(conn, recordId, returnDate);
        } finally {
            DBUtil.close(conn);
        }
    }

    /**
     * 还书：更新借阅记录（事务内调用）
     */
    public boolean returnBook(Connection conn, int recordId, LocalDate returnDate) throws SQLException {
        String sql = "UPDATE borrow_records SET return_date = ?, status = '已归还' WHERE id = ?";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setDate(1, Date.valueOf(returnDate));
            ps.setInt(2, recordId);
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps);
        }
    }

    /**
     * 批量刷新超期状态：将已超过应还日期且未归还的记录更新为"已超期"
     */
    public int refreshOverdueStatus() throws SQLException {
        String sql = "UPDATE borrow_records SET status = '已超期' " +
                "WHERE status = '借阅中' AND due_date < CURDATE()";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            return ps.executeUpdate();
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    private List<BorrowRecord> queryList(String sql) throws SQLException {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            return mapResultSet(rs);
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    private List<BorrowRecord> mapResultSet(ResultSet rs) throws SQLException {
        List<BorrowRecord> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return list;
    }

    private BorrowRecord mapRow(ResultSet rs) throws SQLException {
        BorrowRecord record = new BorrowRecord();
        record.setId(rs.getInt("id"));
        record.setStudentId(rs.getInt("student_id"));
        record.setBookId(rs.getInt("book_id"));
        record.setStudentName(rs.getString("student_name"));
        record.setBookName(rs.getString("book_name"));
        Date borrowDate = rs.getDate("borrow_date");
        if (borrowDate != null) {
            record.setBorrowDate(borrowDate.toLocalDate());
        }
        Date dueDate = rs.getDate("due_date");
        if (dueDate != null) {
            record.setDueDate(dueDate.toLocalDate());
        }
        Date returnDate = rs.getDate("return_date");
        if (returnDate != null) {
            record.setReturnDate(returnDate.toLocalDate());
        }
        record.setStatus(rs.getString("status"));
        if (rs.getTimestamp("created_at") != null) {
            record.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return record;
    }
}
