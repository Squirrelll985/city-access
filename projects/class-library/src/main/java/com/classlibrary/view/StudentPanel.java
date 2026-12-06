package com.classlibrary.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * 学生管理面板
 */
public class StudentPanel extends JPanel {

    private final JTable table;
    private final DefaultTableModel tableModel;

    private final JTextField idField = new JTextField(8);
    private final JTextField studentCodeField = new JTextField(12);
    private final JTextField nameField = new JTextField(10);
    private final JComboBox<String> genderCombo = new JComboBox<>(new String[]{"男", "女"});
    private final JTextField classNameField = new JTextField(15);
    private final JTextField phoneField = new JTextField(12);
    private final JTextField searchField = new JTextField(15);

    private final JButton addButton = new JButton("添加");
    private final JButton updateButton = new JButton("修改");
    private final JButton deleteButton = new JButton("删除");
    private final JButton searchButton = new JButton("查询");
    private final JButton refreshButton = new JButton("刷新");

    public StudentPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"ID", "学生编号", "姓名", "性别", "班级", "电话", "创建时间"};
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
        formPanel.setBorder(BorderFactory.createTitledBorder("学生信息"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(formPanel, gbc, 0, "ID：", idField, "学生编号：", studentCodeField);
        addFormRow(formPanel, gbc, 1, "姓名：", nameField, "性别：", genderCombo);
        addFormRow(formPanel, gbc, 2, "班级：", classNameField, "电话：", phoneField);
        addFormRow(formPanel, gbc, 3, "查询关键字：", searchField, "", new JLabel(""));

        idField.setEditable(false);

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

    public JTable getTable() { return table; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JTextField getIdField() { return idField; }
    public JTextField getStudentCodeField() { return studentCodeField; }
    public JTextField getNameField() { return nameField; }
    public JComboBox<String> getGenderCombo() { return genderCombo; }
    public JTextField getClassNameField() { return classNameField; }
    public JTextField getPhoneField() { return phoneField; }
    public JTextField getSearchField() { return searchField; }
    public JButton getAddButton() { return addButton; }
    public JButton getUpdateButton() { return updateButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JButton getSearchButton() { return searchButton; }
    public JButton getRefreshButton() { return refreshButton; }
}
