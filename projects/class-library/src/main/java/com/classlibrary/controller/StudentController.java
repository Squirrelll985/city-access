package com.classlibrary.controller;

import com.classlibrary.model.Student;
import com.classlibrary.service.StudentService;
import com.classlibrary.view.StudentPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 学生管理控制器
 */
public class StudentController {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final StudentPanel panel;
    private final StudentService studentService = new StudentService();
    private final DefaultTableModel tableModel;

    public StudentController(StudentPanel panel) {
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

    public void refreshTable() {
        try {
            List<Student> students = studentService.findAll();
            loadTableData(students);
            clearForm();
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleAdd() {
        try {
            Student student = buildStudentFromForm();
            String error = studentService.addStudent(student);
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "添加学生成功", "成功", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                JOptionPane.showMessageDialog(panel, error, "添加失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleUpdate() {
        String idText = panel.getIdField().getText().trim();
        if (idText.isEmpty()) {
            JOptionPane.showMessageDialog(panel, "请先在表格中选择要修改的学生", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Student student = buildStudentFromForm();
            student.setId(Integer.parseInt(idText));
            String error = studentService.updateStudent(student);
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "修改学生成功", "成功", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                JOptionPane.showMessageDialog(panel, error, "修改失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void handleDelete() {
        String idText = panel.getIdField().getText().trim();
        if (idText.isEmpty()) {
            JOptionPane.showMessageDialog(panel, "请先在表格中选择要删除的学生", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(panel, "确定要删除该学生吗？", "确认删除", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            String error = studentService.deleteStudent(Integer.parseInt(idText));
            if (error == null) {
                JOptionPane.showMessageDialog(panel, "删除学生成功", "成功", JOptionPane.INFORMATION_MESSAGE);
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
            List<Student> students = studentService.search(keyword);
            loadTableData(students);
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private Student buildStudentFromForm() {
        Student student = new Student();
        student.setStudentCode(panel.getStudentCodeField().getText().trim());
        student.setName(panel.getNameField().getText().trim());
        student.setGender((String) panel.getGenderCombo().getSelectedItem());
        student.setClassName(panel.getClassNameField().getText().trim());
        student.setPhone(panel.getPhoneField().getText().trim());
        return student;
    }

    private void fillFormFromSelectedRow() {
        int row = panel.getTable().getSelectedRow();
        if (row < 0) {
            return;
        }
        panel.getIdField().setText(String.valueOf(tableModel.getValueAt(row, 0)));
        panel.getStudentCodeField().setText(String.valueOf(tableModel.getValueAt(row, 1)));
        panel.getNameField().setText(String.valueOf(tableModel.getValueAt(row, 2)));
        panel.getGenderCombo().setSelectedItem(tableModel.getValueAt(row, 3));
        panel.getClassNameField().setText(String.valueOf(tableModel.getValueAt(row, 4)));
        panel.getPhoneField().setText(String.valueOf(tableModel.getValueAt(row, 5)));
    }

    private void clearForm() {
        panel.getIdField().setText("");
        panel.getStudentCodeField().setText("");
        panel.getNameField().setText("");
        panel.getGenderCombo().setSelectedIndex(0);
        panel.getClassNameField().setText("");
        panel.getPhoneField().setText("");
        panel.getSearchField().setText("");
    }

    private void loadTableData(List<Student> students) {
        tableModel.setRowCount(0);
        for (Student student : students) {
            String createdAt = student.getCreatedAt() != null ? student.getCreatedAt().format(DT_FMT) : "";
            tableModel.addRow(new Object[]{
                    student.getId(),
                    student.getStudentCode(),
                    student.getName(),
                    student.getGender(),
                    student.getClassName(),
                    student.getPhone(),
                    createdAt
            });
        }
    }

    private void showDbError(SQLException ex) {
        JOptionPane.showMessageDialog(panel, "数据库操作失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
    }
}
