package com.classlibrary.view;

import com.classlibrary.controller.BookController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * 图书管理面板
 */
public class BookPanel extends JPanel {

    private final JTable table;
    private final DefaultTableModel tableModel;

    private final JTextField idField = new JTextField(8);
    private final JTextField bookCodeField = new JTextField(12);
    private final JTextField bookNameField = new JTextField(15);
    private final JTextField authorField = new JTextField(10);
    private final JTextField publisherField = new JTextField(12);
    private final JTextField categoryField = new JTextField(10);
    private final JTextField totalQtyField = new JTextField(6);
    private final JTextField availableQtyField = new JTextField(6);
    private final JTextField searchField = new JTextField(15);

    private final JButton addButton = new JButton("添加");
    private final JButton updateButton = new JButton("修改");
    private final JButton deleteButton = new JButton("删除");
    private final JButton searchButton = new JButton("查询");
    private final JButton refreshButton = new JButton("刷新");

    private BookController bookController;

    public BookPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 表格
        String[] columns = {"ID", "图书编号", "图书名称", "作者", "出版社", "分类", "总数量", "可借数量", "创建时间"};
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
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        // 输入表单
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("图书信息"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(formPanel, gbc, 0, "ID：", idField, "图书编号：", bookCodeField);
        addFormRow(formPanel, gbc, 1, "图书名称：", bookNameField, "作者：", authorField);
        addFormRow(formPanel, gbc, 2, "出版社：", publisherField, "分类：", categoryField);
        addFormRow(formPanel, gbc, 3, "总数量：", totalQtyField, "可借数量：", availableQtyField);
        addFormRow(formPanel, gbc, 4, "查询关键字：", searchField, "", new JLabel(""));

        idField.setEditable(false);
        availableQtyField.setEditable(true);

        // 按钮栏
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(searchButton);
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

    public void setBookController(BookController bookController) {
        this.bookController = bookController;
    }

    public BookController getBookController() {
        return bookController;
    }

    public void refreshData() {
        if (bookController != null) {
            bookController.refreshTable();
        }
    }

    public JTable getTable() { return table; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JTextField getIdField() { return idField; }
    public JTextField getBookCodeField() { return bookCodeField; }
    public JTextField getBookNameField() { return bookNameField; }
    public JTextField getAuthorField() { return authorField; }
    public JTextField getPublisherField() { return publisherField; }
    public JTextField getCategoryField() { return categoryField; }
    public JTextField getTotalQtyField() { return totalQtyField; }
    public JTextField getAvailableQtyField() { return availableQtyField; }
    public JTextField getSearchField() { return searchField; }
    public JButton getAddButton() { return addButton; }
    public JButton getUpdateButton() { return updateButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JButton getSearchButton() { return searchButton; }
    public JButton getRefreshButton() { return refreshButton; }
}
