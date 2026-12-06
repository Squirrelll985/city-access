package com.classlibrary.controller;

import com.classlibrary.model.Admin;
import com.classlibrary.service.AdminService;
import com.classlibrary.view.LoginFrame;
import com.classlibrary.view.MainFrame;

import javax.swing.*;
import java.sql.SQLException;

/**
 * 登录控制器
 */
public class LoginController {

    private final LoginFrame loginFrame;
    private final AdminService adminService = new AdminService();

    public LoginController(LoginFrame loginFrame) {
        this.loginFrame = loginFrame;
        initListeners();
    }

    private void initListeners() {
        loginFrame.getLoginButton().addActionListener(e -> handleLogin());
        // 回车键登录
        loginFrame.getPasswordField().addActionListener(e -> handleLogin());
    }

    private void handleLogin() {
        String username = loginFrame.getUsernameField().getText().trim();
        String password = new String(loginFrame.getPasswordField().getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(loginFrame, "请输入用户名和密码", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Admin admin = adminService.login(username, password);
            if (admin != null) {
                JOptionPane.showMessageDialog(loginFrame, "登录成功，欢迎 " + admin.getUsername() + "！", "成功", JOptionPane.INFORMATION_MESSAGE);
                loginFrame.dispose();
                MainFrame mainFrame = new MainFrame();
                mainFrame.setVisible(true);
            } else {
                JOptionPane.showMessageDialog(loginFrame, "用户名或密码错误", "登录失败", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(loginFrame,
                    "数据库连接失败：" + ex.getMessage(),
                    "错误",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
