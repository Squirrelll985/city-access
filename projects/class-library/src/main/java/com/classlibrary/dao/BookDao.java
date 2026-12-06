package com.classlibrary.dao;

import com.classlibrary.model.Book;
import com.classlibrary.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 图书数据访问层
 */
public class BookDao {

    /**
     * 查询所有图书
     */
    public List<Book> findAll() throws SQLException {
        String sql = "SELECT id, book_code, book_name, author, publisher, category, " +
                "total_quantity, available_quantity, created_at FROM books ORDER BY id";
        return queryList(sql);
    }

    /**
     * 按关键字查询图书（编号、名称、作者）
     */
    public List<Book> search(String keyword) throws SQLException {
        String sql = "SELECT id, book_code, book_name, author, publisher, category, " +
                "total_quantity, available_quantity, created_at FROM books " +
                "WHERE book_code LIKE ? OR book_name LIKE ? OR author LIKE ? ORDER BY id";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            String pattern = "%" + keyword + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            rs = ps.executeQuery();
            return mapResultSet(rs);
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 根据 ID 查询图书
     */
    public Book findById(int id) throws SQLException {
        String sql = "SELECT id, book_code, book_name, author, publisher, category, " +
                "total_quantity, available_quantity, created_at FROM books WHERE id = ?";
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
     * 添加图书
     */
    public int insert(Book book) throws SQLException {
        String sql = "INSERT INTO books (book_code, book_name, author, publisher, category, " +
                "total_quantity, available_quantity) VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, book.getBookCode());
            ps.setString(2, book.getBookName());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getPublisher());
            ps.setString(5, book.getCategory());
            ps.setInt(6, book.getTotalQuantity());
            ps.setInt(7, book.getAvailableQuantity());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 修改图书
     */
    public boolean update(Book book) throws SQLException {
        String sql = "UPDATE books SET book_code=?, book_name=?, author=?, publisher=?, " +
                "category=?, total_quantity=?, available_quantity=? WHERE id=?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, book.getBookCode());
            ps.setString(2, book.getBookName());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getPublisher());
            ps.setString(5, book.getCategory());
            ps.setInt(6, book.getTotalQuantity());
            ps.setInt(7, book.getAvailableQuantity());
            ps.setInt(8, book.getId());
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 删除图书
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM books WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 减少可借数量（借书时）
     */
    public boolean decreaseAvailable(int bookId) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try {
            return decreaseAvailable(conn, bookId);
        } finally {
            DBUtil.close(conn);
        }
    }

    /**
     * 减少可借数量（事务内调用）
     */
    public boolean decreaseAvailable(Connection conn, int bookId) throws SQLException {
        String sql = "UPDATE books SET available_quantity = available_quantity - 1 " +
                "WHERE id = ? AND available_quantity > 0";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, bookId);
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps);
        }
    }

    /**
     * 增加可借数量（还书时）
     */
    public boolean increaseAvailable(int bookId) throws SQLException {
        Connection conn = DBUtil.getConnection();
        try {
            return increaseAvailable(conn, bookId);
        } finally {
            DBUtil.close(conn);
        }
    }

    /**
     * 增加可借数量（事务内调用）
     */
    public boolean increaseAvailable(Connection conn, int bookId) throws SQLException {
        String sql = "UPDATE books SET available_quantity = available_quantity + 1 WHERE id = ?";
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement(sql);
            ps.setInt(1, bookId);
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps);
        }
    }

    /**
     * 统计某图书未归还的借阅记录数量
     */
    public int countUnreturnedByBookId(int bookId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM borrow_records WHERE book_id = ? AND status IN ('借阅中', '已超期')";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, bookId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    private List<Book> queryList(String sql) throws SQLException {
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

    private List<Book> mapResultSet(ResultSet rs) throws SQLException {
        List<Book> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return list;
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setId(rs.getInt("id"));
        book.setBookCode(rs.getString("book_code"));
        book.setBookName(rs.getString("book_name"));
        book.setAuthor(rs.getString("author"));
        book.setPublisher(rs.getString("publisher"));
        book.setCategory(rs.getString("category"));
        book.setTotalQuantity(rs.getInt("total_quantity"));
        book.setAvailableQuantity(rs.getInt("available_quantity"));
        if (rs.getTimestamp("created_at") != null) {
            book.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return book;
    }
}
