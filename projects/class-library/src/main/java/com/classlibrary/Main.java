package com.classlibrary;

import com.classlibrary.util.DBUtil;
import com.classlibrary.view.LoginFrame;

import javax.swing.*;

/**
 * 程序入口类
 * 启动班级图书角借阅管理系统
 */
public class Main {

    public static void main(String[] args) {
        // 使用系统默认外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // 忽略外观设置失败
        }

        // 启动时测试数据库连接
        SwingUtilities.invokeLater(() -> {
            if (!DBUtil.testConnection()) {
                JOptionPane.showMessageDialog(null,
                        "数据库连接失败！\n请检查 MySQL 是否已启动，\n并确认已执行 SQL 脚本初始化数据库 class_library_db。",
                        "连接错误",
                        JOptionPane.ERROR_MESSAGE);
            }
            new LoginFrame().setVisible(true);
        });
    }
}
