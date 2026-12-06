package com.classlibrary.controller;

import com.classlibrary.model.BorrowRecord;
import com.classlibrary.model.RankItem;
import com.classlibrary.service.BorrowService;
import com.classlibrary.service.StatisticsService;
import com.classlibrary.view.OverduePanel;
import com.classlibrary.view.StatisticsPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 统计与超期控制器
 */
public class StatisticsController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final OverduePanel overduePanel;
    private final StatisticsPanel statisticsPanel;
    private final BorrowService borrowService = new BorrowService();
    private final StatisticsService statisticsService = new StatisticsService();

    public StatisticsController(OverduePanel overduePanel, StatisticsPanel statisticsPanel) {
        this.overduePanel = overduePanel;
        this.statisticsPanel = statisticsPanel;
        initListeners();
        refreshOverdueTable();
        refreshStatistics();
    }

    private void initListeners() {
        overduePanel.getQueryButton().addActionListener(e -> refreshOverdueTable());
        overduePanel.getRefreshStatusButton().addActionListener(e -> handleRefreshOverdueStatus());
        statisticsPanel.getRefreshButton().addActionListener(e -> refreshStatistics());
    }

    /**
     * 刷新超期记录表格
     */
    public void refreshOverdueTable() {
        try {
            List<BorrowRecord> records = borrowService.findOverdue();
            DefaultTableModel model = overduePanel.getTableModel();
            model.setRowCount(0);
            for (BorrowRecord record : records) {
                String borrowDate = record.getBorrowDate() != null ? record.getBorrowDate().format(DATE_FMT) : "";
                String dueDate = record.getDueDate() != null ? record.getDueDate().format(DATE_FMT) : "";
                model.addRow(new Object[]{
                        record.getId(),
                        record.getStudentId(),
                        record.getStudentName(),
                        record.getBookId(),
                        record.getBookName(),
                        borrowDate,
                        dueDate,
                        record.getStatus()
                });
            }
        } catch (SQLException ex) {
            showDbError(overduePanel, ex);
        }
    }

    /**
     * 一键刷新超期状态
     */
    private void handleRefreshOverdueStatus() {
        try {
            int count = borrowService.refreshOverdueStatus();
            JOptionPane.showMessageDialog(overduePanel,
                    "已更新 " + count + " 条借阅记录为【已超期】状态",
                    "刷新完成",
                    JOptionPane.INFORMATION_MESSAGE);
            refreshOverdueTable();
            refreshStatistics();
        } catch (SQLException ex) {
            showDbError(overduePanel, ex);
        }
    }

    /**
     * 刷新统计分析数据
     */
    public void refreshStatistics() {
        try {
            // 最受欢迎图书 TOP5
            List<RankItem> topBooks = statisticsService.getTopBooks();
            DefaultTableModel bookModel = statisticsPanel.getTopBookTableModel();
            bookModel.setRowCount(0);
            int rank = 1;
            for (RankItem item : topBooks) {
                bookModel.addRow(new Object[]{rank++, item.getName(), item.getCount()});
            }

            // 学生借阅排行榜 TOP5
            List<RankItem> topStudents = statisticsService.getTopStudents();
            DefaultTableModel studentModel = statisticsPanel.getTopStudentTableModel();
            studentModel.setRowCount(0);
            rank = 1;
            for (RankItem item : topStudents) {
                studentModel.addRow(new Object[]{rank++, item.getName(), item.getCount()});
            }

            // 状态数量统计
            Map<String, Integer> statusCounts = statisticsService.getStatusCounts();
            int borrowing = statisticsService.getCountByStatus(statusCounts, "借阅中");
            int returned = statisticsService.getCountByStatus(statusCounts, "已归还");
            int overdue = statisticsService.getCountByStatus(statusCounts, "已超期");

            statisticsPanel.getBorrowingLabel().setText("当前借阅中：" + borrowing + " 本");
            statisticsPanel.getReturnedLabel().setText("已归还：" + returned + " 本");
            statisticsPanel.getOverdueLabel().setText("超期未还：" + overdue + " 本");
        } catch (SQLException ex) {
            showDbError(statisticsPanel, ex);
        }
    }

    private void showDbError(java.awt.Component parent, SQLException ex) {
        JOptionPane.showMessageDialog(parent, "数据库操作失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
    }
}
