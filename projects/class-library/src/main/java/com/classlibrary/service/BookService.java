package com.classlibrary.service;

import com.classlibrary.dao.BookDao;
import com.classlibrary.model.Book;

import java.sql.SQLException;
import java.util.List;

/**
 * 图书业务逻辑层
 */
public class BookService {

    private final BookDao bookDao = new BookDao();

    public List<Book> findAll() throws SQLException {
        return bookDao.findAll();
    }

    public List<Book> search(String keyword) throws SQLException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return bookDao.findAll();
        }
        return bookDao.search(keyword.trim());
    }

    public Book findById(int id) throws SQLException {
        return bookDao.findById(id);
    }

    /**
     * 添加图书
     */
    public String addBook(Book book) throws SQLException {
        if (book.getBookCode() == null || book.getBookCode().trim().isEmpty()) {
            return "图书编号不能为空";
        }
        if (book.getBookName() == null || book.getBookName().trim().isEmpty()) {
            return "图书名称不能为空";
        }
        if (book.getTotalQuantity() == null || book.getTotalQuantity() < 0) {
            return "总数量不能为负数";
        }
        // 新增图书时，可借数量默认等于总数量
        if (book.getAvailableQuantity() == null) {
            book.setAvailableQuantity(book.getTotalQuantity());
        }
        int id = bookDao.insert(book);
        return id > 0 ? null : "添加失败";
    }

    /**
     * 修改图书
     */
    public String updateBook(Book book) throws SQLException {
        if (book.getId() == null) {
            return "请选择要修改的图书";
        }
        if (book.getBookCode() == null || book.getBookCode().trim().isEmpty()) {
            return "图书编号不能为空";
        }
        if (book.getBookName() == null || book.getBookName().trim().isEmpty()) {
            return "图书名称不能为空";
        }
        if (book.getTotalQuantity() == null || book.getTotalQuantity() < 0) {
            return "总数量不能为负数";
        }
        if (book.getAvailableQuantity() == null || book.getAvailableQuantity() < 0) {
            return "可借数量不能为负数";
        }
        if (book.getAvailableQuantity() > book.getTotalQuantity()) {
            return "可借数量不能大于总数量";
        }
        boolean success = bookDao.update(book);
        return success ? null : "修改失败";
    }

    /**
     * 删除图书
     */
    public String deleteBook(int id) throws SQLException {
        int unreturned = bookDao.countUnreturnedByBookId(id);
        if (unreturned > 0) {
            return "该图书存在未归还的借阅记录，无法删除";
        }
        boolean success = bookDao.delete(id);
        return success ? null : "删除失败，图书可能不存在";
    }
}
