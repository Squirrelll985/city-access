package com.classlibrary.service;

import com.classlibrary.dao.BookDao;
import com.classlibrary.dao.BorrowRecordDao;
import com.classlibrary.dao.StudentDao;
import com.classlibrary.model.Book;
import com.classlibrary.model.BorrowRecord;
import com.classlibrary.model.Student;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import com.classlibrary.util.DBUtil;

/**
 * 借阅业务逻辑层
 */
public class BorrowService {

    private final BorrowRecordDao borrowRecordDao = new BorrowRecordDao();
    private final BookDao bookDao = new BookDao();
    private final StudentDao studentDao = new StudentDao();

    public List<BorrowRecord> findAll() throws SQLException {
        return borrowRecordDao.findAll();
    }

    public List<BorrowRecord> findBorrowing() throws SQLException {
        return borrowRecordDao.findBorrowing();
    }

    public List<BorrowRecord> findOverdue() throws SQLException {
        return borrowRecordDao.findOverdue();
    }

    public BorrowRecord findById(int id) throws SQLException {
        return borrowRecordDao.findById(id);
    }

    /**
     * 借书业务
     *
     * @param studentId  学生 ID
     * @param bookId     图书 ID
     * @param borrowDays 借阅天数
     * @return 错误信息，成功返回 null
     */
    public String borrowBook(int studentId, int bookId, int borrowDays) throws SQLException {
        // 检查学生是否存在
        Student student = studentDao.findById(studentId);
        if (student == null) {
            return "学生不存在";
        }

        // 检查图书是否存在
        Book book = bookDao.findById(bookId);
        if (book == null) {
            return "图书不存在";
        }

        // 检查库存
        if (book.getAvailableQuantity() <= 0) {
            return "图书库存不足";
        }

        if (borrowDays <= 0) {
            return "借阅天数必须大于 0";
        }

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            // 减少库存
            boolean decreased = bookDao.decreaseAvailable(conn, bookId);
            if (!decreased) {
                conn.rollback();
                return "图书库存不足";
            }

            // 创建借阅记录
            BorrowRecord record = new BorrowRecord();
            record.setStudentId(studentId);
            record.setBookId(bookId);
            record.setBorrowDate(LocalDate.now());
            record.setDueDate(LocalDate.now().plusDays(borrowDays));
            record.setStatus("借阅中");

            int recordId = borrowRecordDao.insert(conn, record);
            if (recordId <= 0) {
                conn.rollback();
                return "借书失败";
            }

            conn.commit();
            return null;
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
                DBUtil.close(conn);
            }
        }
    }

    /**
     * 还书业务
     *
     * @param recordId 借阅记录 ID
     * @return 错误信息，成功返回 null
     */
    public String returnBook(int recordId) throws SQLException {
        BorrowRecord record = borrowRecordDao.findById(recordId);
        if (record == null) {
            return "借阅记录不存在";
        }
        if ("已归还".equals(record.getStatus())) {
            return "该记录已经归还";
        }

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            boolean updated = borrowRecordDao.returnBook(conn, recordId, LocalDate.now());
            if (!updated) {
                conn.rollback();
                return "还书失败";
            }

            boolean increased = bookDao.increaseAvailable(conn, record.getBookId());
            if (!increased) {
                conn.rollback();
                return "还书失败：更新图书库存失败";
            }

            conn.commit();
            return null;
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
                DBUtil.close(conn);
            }
        }
    }

    /**
     * 刷新超期状态
     *
     * @return 更新的记录数
     */
    public int refreshOverdueStatus() throws SQLException {
        return borrowRecordDao.refreshOverdueStatus();
    }
}
