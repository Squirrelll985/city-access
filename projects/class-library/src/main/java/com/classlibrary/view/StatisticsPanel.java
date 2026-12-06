package com.classlibrary.view;

import com.classlibrary.controller.StatisticsController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * 统计分析面板
 */
public class StatisticsPanel extends JPanel {

    private final JTable topBookTable;
    private final DefaultTableModel topBookTableModel;
    private final JTable topStudentTable;
    private final DefaultTableModel topStudentTableModel;

    private final JLabel borrowingLabel = new JLabel("当前借阅中：0 本");
    private final JLabel returnedLabel = new JLabel("已归还：0 本");
    private final JLabel overdueLabel = new JLabel("超期未还：0 本");

    private final JButton refreshButton = new JButton("刷新统计数据");

    private StatisticsController statisticsController;

    public StatisticsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 状态统计区域
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 30, 10));
        statusPanel.setBorder(BorderFactory.createTitledBorder("借阅状态统计"));
        borrowingLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        returnedLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        overdueLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        overdueLabel.setForeground(Color.RED);
        statusPanel.add(borrowingLabel);
        statusPanel.add(returnedLabel);
        statusPanel.add(overdueLabel);
        statusPanel.add(refreshButton);

        // TOP5 表格区域
        JPanel topPanel = new JPanel(new GridLayout(1, 2, 15, 0));

        topBookTableModel = new DefaultTableModel(new String[]{"排名", "图书名称", "借阅次数"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        topBookTable = new JTable(topBookTableModel);
        topBookTable.setRowHeight(25);
        JPanel bookPanel = new JPanel(new BorderLayout());
        bookPanel.setBorder(BorderFactory.createTitledBorder("最受欢迎图书 TOP5"));
        bookPanel.add(new JScrollPane(topBookTable), BorderLayout.CENTER);

        topStudentTableModel = new DefaultTableModel(new String[]{"排名", "学生姓名", "借阅次数"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        topStudentTable = new JTable(topStudentTableModel);
        topStudentTable.setRowHeight(25);
        JPanel studentPanel = new JPanel(new BorderLayout());
        studentPanel.setBorder(BorderFactory.createTitledBorder("学生借阅排行榜 TOP5"));
        studentPanel.add(new JScrollPane(topStudentTable), BorderLayout.CENTER);

        topPanel.add(bookPanel);
        topPanel.add(studentPanel);

        add(statusPanel, BorderLayout.NORTH);
        add(topPanel, BorderLayout.CENTER);
    }

    public void setStatisticsController(StatisticsController statisticsController) {
        this.statisticsController = statisticsController;
    }

    public void refreshData() {
        if (statisticsController != null) {
            statisticsController.refreshStatistics();
        }
    }

    public DefaultTableModel getTopBookTableModel() { return topBookTableModel; }
    public DefaultTableModel getTopStudentTableModel() { return topStudentTableModel; }
    public JLabel getBorrowingLabel() { return borrowingLabel; }
    public JLabel getReturnedLabel() { return returnedLabel; }
    public JLabel getOverdueLabel() { return overdueLabel; }
    public JButton getRefreshButton() { return refreshButton; }
}
