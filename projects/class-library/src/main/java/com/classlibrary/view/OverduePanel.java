package com.classlibrary.view;

import com.classlibrary.controller.StatisticsController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * 超期提醒面板
 */
public class OverduePanel extends JPanel {

    private final JTable table;
    private final DefaultTableModel tableModel;

    private final JButton queryButton = new JButton("查询超期记录");
    private final JButton refreshStatusButton = new JButton("刷新超期状态");

    private StatisticsController statisticsController;

    public OverduePanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"记录ID", "学生ID", "学生姓名", "图书ID", "图书名称", "借出日期", "应还日期", "状态"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(25);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

        JLabel titleLabel = new JLabel("超期未还图书列表（应还日期已过且未归还的记录）");
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(titleLabel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        buttonPanel.add(queryButton);
        buttonPanel.add(refreshStatusButton);

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(topPanel, BorderLayout.NORTH);
        northPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(northPanel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void setStatisticsController(StatisticsController statisticsController) {
        this.statisticsController = statisticsController;
    }

    public void refreshData() {
        if (statisticsController != null) {
            statisticsController.refreshOverdueTable();
        }
    }

    public JTable getTable() { return table; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JButton getQueryButton() { return queryButton; }
    public JButton getRefreshStatusButton() { return refreshStatusButton; }
}
