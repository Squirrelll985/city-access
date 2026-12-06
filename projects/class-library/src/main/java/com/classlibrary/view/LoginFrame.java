package com.classlibrary.view;

import com.classlibrary.controller.LoginController;

import javax.swing.*;
import java.awt.*;

/**
 * 登录界面
 */
public class LoginFrame extends JFrame {

    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JButton loginButton;

    public LoginFrame() {
        setTitle("班级图书角借阅管理系统 - 登录");
        setSize(420, 280);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        JLabel titleLabel = new JLabel("班级图书角借阅管理系统", SwingConstants.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 20));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 15));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 10, 0));

        formPanel.add(new JLabel("用户名："));
        usernameField = new JTextField();
        usernameField.setText("admin");
        formPanel.add(usernameField);

        formPanel.add(new JLabel("密码："));
        passwordField = new JPasswordField();
        passwordField.setText("123456");
        formPanel.add(passwordField);

        formPanel.add(new JLabel(""));
        loginButton = new JButton("登 录");
        loginButton.setFont(new Font("微软雅黑", Font.BOLD, 14));
        formPanel.add(loginButton);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        JLabel tipLabel = new JLabel("默认账号：admin  密码：123456", SwingConstants.CENTER);
        tipLabel.setForeground(Color.GRAY);
        mainPanel.add(tipLabel, BorderLayout.SOUTH);

        add(mainPanel);

        // 绑定控制器
        new LoginController(this);
    }

    public JTextField getUsernameField() {
        return usernameField;
    }

    public JPasswordField getPasswordField() {
        return passwordField;
    }

    public JButton getLoginButton() {
        return loginButton;
    }
}
