package com.classlibrary.controller;

import com.classlibrary.model.Book;
import com.classlibrary.service.BookService;
import com.classlibrary.view.BookPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 图书管理控制器
 */
public class BookController {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BookPanel panel;
    private final BookService bookService = new BookService();
    private final DefaultTableModel tableModel;

    public BookController(BookPanel panel) {
        this.panel = panel;
        this.tableModel = panel.getTableModel();
        initListeners();
        refreshTable();
    }

    private void initListeners() {
        panel.getAddButton().addActionListener(e -> handleAdd());
        panel.getUpdateButton().addActionListener(e -> handleUpdate());
        panel.getDeleteButton().addActionListener(e -> handleDelete());
        panel.getSearchButton().addActionListener(e -> handleSearch());
        panel.getRefreshButton().addActionListener(e -> refreshTable());

        panel.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFormFromSelectedRow();
            }
        });
    }

    /**
     * 刷新图书列表
     */
    public void refreshTable() {
        try {
            List<Book> books = bookService.findAll();
            loadTableData(books);
            clearForm();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleAdd() {
        try {
            Book book = buildBookFromForm(false);
            String error = bookService.addBook(book);
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "添加图书成功", "成功", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                JOptionPane.showMessageDialog(panel, error, "添加失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel, "数量必须为整数", "输入错误", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleUpdate() {
        String idText = panel.getIdField().getText().trim();
        if (idText.isEmpty()) {
            JOptionPane.showMessageDialog(panel, "请先在表格中选择要修改的图书", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Book book = buildBookFromForm(true);
            book.setId(Integer.parseInt(idText));
            String error = bookService.updateBook(book);
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "修改图书成功", "成功", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                JOptionPane.showMessageDialog(panel, error, "修改失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel, "数量必须为整数", "输入错误", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleDelete() {
        String idText = panel.getIdField().getText().trim();
        if (idText.isEmpty()) {
            JOptionPane.showMessageDialog(panel, "请先在表格中选择要删除的图书", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(panel, "确定要删除该图书吗？", "确认删除", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            String error = bookService.deleteBook(Integer.parseInt(idText));
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "删除图书成功", "成功", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                JOptionPane.showMessageDialog(panel, error, "删除失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleSearch() {
        String keyword = panel.getSearchField().getText().trim();
        try {
            List<Book> books = bookService.search(keyword);
            loadTableData(books);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private Book buildBookFromForm(boolean includeAvailable) {
        Book book = new Book();
        book.setBookCode(panel.getBookCodeField().getText().trim());
        book.setBookName(panel.getBookNameField().getText().trim());
        book.setAuthor(panel.getAuthorField().getText().trim());
        book.setPublisher(panel.getPublisherField().getText().trim());
        book.setCategory(panel.getCategoryField().getText().trim());
        book.setTotalQuantity(Integer.parseInt(panel.getTotalQtyField().getText().trim()));
        if (includeAvailable) {
            book.setAvailableQuantity(Integer.parseInt(panel.getAvailableQtyField().getText().trim()));
        }
        return book;
    }

    private void fillFormFromSelectedRow() {
        int row = panel.getTable().getSelectedRow();
        if (row < 0) {
            return;
        }
        panel.getIdField().setText(String.valueOf(tableModel.getValueAt(row, 0)));
        panel.getBookCodeField().setText(String.valueOf(tableModel.getValueAt(row, 1)));
        panel.getBookNameField().setText(String.valueOf(tableModel.getValueAt(row, 2)));
        panel.getAuthorField().setText(String.valueOf(tableModel.getValueAt(row, 3)));
        panel.getPublisherField().setText(String.valueOf(tableModel.getValueAt(row, 4)));
        panel.getCategoryField().setText(String.valueOf(tableModel.getValueAt(row, 5)));
        panel.getTotalQtyField().setText(String.valueOf(tableModel.getValueAt(row, 6)));
        panel.getAvailableQtyField().setText(String.valueOf(tableModel.getValueAt(row, 7)));
    }

    private void clearForm() {
        panel.getIdField().setText("");
        panel.getBookCodeField().setText("");
        panel.getBookNameField().setText("");
        panel.getAuthorField().setText("");
        panel.getPublisherField().setText("");
        panel.getCategoryField().setText("");
        panel.getTotalQtyField().setText("");
        panel.getAvailableQtyField().setText("");
        panel.getSearchField().setText("");
    }

    private void loadTableData(List<Book> books) {
        tableModel.setRowCount(0);
        for (Book book : books) {
            String createdAt = book.getCreatedAt() != null ? book.getCreatedAt().format(DT_FMT) : "";
            tableModel.addRow(new Object[]{
                    book.getId(),
                    book.getBookCode(),
                    book.getBookName(),
                    book.getAuthor(),
                    book.getPublisher(),
                    book.getCategory(),
                    book.getTotalQuantity(),
                    book.getAvailableQuantity(),
                    createdAt
            });
        }
    }

    private void showDbError(SQLException ex) {
        JOptionPane.showMessageDialog(panel, "数据库操作失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
    }
}
