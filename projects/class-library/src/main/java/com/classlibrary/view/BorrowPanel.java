package com.classlibrary.view;

import com.classlibrary.controller.BorrowController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * 借阅管理面板
 */
public class BorrowPanel extends JPanel {

    private final JTable table;
    private final DefaultTableModel tableModel;

    private final JTextField recordIdField = new JTextField(8);
    private final JTextField studentIdField = new JTextField(8);
    private final JTextField bookIdField = new JTextField(8);
    private final JTextField borrowDaysField = new JTextField(6);

    private final JButton borrowButton = new JButton("借书");
    private final JButton returnButton = new JButton("还书");
    private final JButton queryAllButton = new JButton("查询全部");
    private final JButton queryBorrowingButton = new JButton("查询借阅中");
    private final JButton refreshButton = new JButton("刷新");

    private BorrowController borrowController;

    public BorrowPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"记录ID", "学生ID", "学生姓名", "图书ID", "图书名称",
                "借出日期", "应还日期", "归还日期", "状态", "创建时间"};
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
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("借阅操作"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(formPanel, gbc, 0, "记录ID（还书用）：", recordIdField, "学生ID：", studentIdField);
        addFormRow(formPanel, gbc, 1, "图书ID：", bookIdField, "借阅天数：", borrowDaysField);

        borrowDaysField.setText("30");
        JLabel tipLabel = new JLabel("提示：借书填写学生ID、图书ID和借阅天数；还书可填写记录ID或选中表格行");
        tipLabel.setForeground(Color.GRAY);
        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        formPanel.add(tipLabel, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        buttonPanel.add(borrowButton);
        buttonPanel.add(returnButton);
        buttonPanel.add(queryAllButton);
        buttonPanel.add(queryBorrowingButton);
        buttonPanel.add(refreshButton);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.add(formPanel, BorderLayout.CENTER);
        southPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(southPanel, BorderLayout.SOUTH);
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row,
                          String label1, JComponent field1, String label2, JComponent field2) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        panel.add(new JLabel(label1), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.5;
        panel.add(field1, gbc);
        gbc.gridx = 2;
        gbc.weightx = 0;
        panel.add(new JLabel(label2), gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.5;
        panel.add(field2, gbc);
    }

    public void setBorrowController(BorrowController borrowController) {
        this.borrowController = borrowController;
    }

    public void refreshData() {
        if (borrowController != null) {
            borrowController.refreshTable();
        }
    }

    public JTable getTable() { return table; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JTextField getRecordIdField() { return recordIdField; }
    public JTextField getStudentIdField() { return studentIdField; }
    public JTextField getBookIdField() { return bookIdField; }
    public JTextField getBorrowDaysField() { return borrowDaysField; }
    public JButton getBorrowButton() { return borrowButton; }
    public JButton getReturnButton() { return returnButton; }
    public JButton getQueryAllButton() { return queryAllButton; }
    public JButton getQueryBorrowingButton() { return queryBorrowingButton; }
    public JButton getRefreshButton() { return refreshButton; }
}
