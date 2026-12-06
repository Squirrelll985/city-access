package com.classlibrary.controller;

import com.classlibrary.model.BorrowRecord;
import com.classlibrary.service.BorrowService;
import com.classlibrary.view.BookPanel;
import com.classlibrary.view.BorrowPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 借阅管理控制器
 */
public class BorrowController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BorrowPanel panel;
    private final BookPanel bookPanel;
    private final BorrowService borrowService = new BorrowService();
    private final DefaultTableModel tableModel;

    public BorrowController(BorrowPanel panel, BookPanel bookPanel) {
        this.panel = panel;
        this.bookPanel = bookPanel;
        this.tableModel = panel.getTableModel();
        initListeners();
        refreshTable();
    }

    private void initListeners() {
        panel.getBorrowButton().addActionListener(e -> handleBorrow());
        panel.getReturnButton().addActionListener(e -> handleReturn());
        panel.getQueryAllButton().addActionListener(e -> refreshTable());
        panel.getQueryBorrowingButton().addActionListener(e -> handleQueryBorrowing());
        panel.getRefreshButton().addActionListener(e -> refreshTable());

        panel.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFormFromSelectedRow();
            }
        });
    }

    public void refreshTable() {
        try {
            List<BorrowRecord> records = borrowService.findAll();
            loadTableData(records);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleBorrow() {
        String studentIdText = panel.getStudentIdField().getText().trim();
        String bookIdText = panel.getBookIdField().getText().trim();
        String daysText = panel.getBorrowDaysField().getText().trim();

        if (studentIdText.isEmpty() || bookIdText.isEmpty() || daysText.isEmpty()) {
            JOptionPane.showMessageDialog(panel, "请填写学生ID、图书ID和借阅天数", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int studentId = Integer.parseInt(studentIdText);
            int bookId = Integer.parseInt(bookIdText);
            int days = Integer.parseInt(daysText);

            String error = borrowService.borrowBook(studentId, bookId, days);
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "借书成功", "成功", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
                // 借书后刷新图书库存
                if (bookPanel != null && bookPanel.getBookController() != null) {
                    bookPanel.getBookController().refreshTable();
                }
                panel.getStudentIdField().setText("");
                panel.getBookIdField().setText("");
            } else {
                JOptionPane.showMessageDialog(panel, error, "借书失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel, "ID 和借阅天数必须为整数", "输入错误", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleReturn() {
        String recordIdText = panel.getRecordIdField().getText().trim();
        if (recordIdText.isEmpty()) {
            // 尝试从选中行获取
            int row = panel.getTable().getSelectedRow();
            if (row >= 0) {
                recordIdText = String.valueOf(tableModel.getValueAt(row, 0));
            }
        }
        if (recordIdText.isEmpty()) {
            JOptionPane.showMessageDialog(panel, "请选择或输入要归还的借阅记录ID", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int recordId = Integer.parseInt(recordIdText);
            String error = borrowService.returnBook(recordId);
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "还书成功", "成功", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
                // 还书后刷新图书库存
                if (bookPanel != null && bookPanel.getBookController() != null) {
                    bookPanel.getBookController().refreshTable();
                }
            } else {
                JOptionPane.showMessageDialog(panel, error, "还书失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel, "记录ID必须为整数", "输入错误", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleQueryBorrowing() {
        try {
            List<BorrowRecord> records = borrowService.findBorrowing();
            loadTableData(records);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void fillFormFromSelectedRow() {
        int row = panel.getTable().getSelectedRow();
        if (row < 0) {
            return;
        }
        panel.getRecordIdField().setText(String.valueOf(tableModel.getValueAt(row, 0)));
        panel.getStudentIdField().setText(String.valueOf(tableModel.getValueAt(row, 1)));
        panel.getBookIdField().setText(String.valueOf(tableModel.getValueAt(row, 2)));
    }

    private void loadTableData(List<BorrowRecord> records) {
        tableModel.setRowCount(0);
        for (BorrowRecord record : records) {
            String borrowDate = record.getBorrowDate() != null ? record.getBorrowDate().format(DATE_FMT) : "";
            String dueDate = record.getDueDate() != null ? record.getDueDate().format(DATE_FMT) : "";
            String returnDate = record.getReturnDate() != null ? record.getReturnDate().format(DATE_FMT) : "";
            String createdAt = record.getCreatedAt() != null ? record.getCreatedAt().format(DT_FMT) : "";
            tableModel.addRow(new Object[]{
                    record.getId(),
                    record.getStudentId(),
                    record.getStudentName(),
                    record.getBookId(),
                    record.getBookName(),
                    borrowDate,
                    dueDate,
                    returnDate,
                    record.getStatus(),
                    createdAt
            });
        }
    }

    private void showDbError(SQLException ex) {
        JOptionPane.showMessageDialog(panel, "数据库操作失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
    }
}
