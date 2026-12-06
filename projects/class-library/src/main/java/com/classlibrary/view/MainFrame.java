package com.classlibrary.view;

import com.classlibrary.controller.BookController;
import com.classlibrary.controller.BorrowController;
import com.classlibrary.controller.StatisticsController;
import com.classlibrary.controller.StudentController;

import javax.swing.*;
import java.awt.*;

/**
 * 系统主界面
 */
public class MainFrame extends JFrame {

    private final BookPanel bookPanel;
    private final StudentPanel studentPanel;
    private final BorrowPanel borrowPanel;
    private final OverduePanel overduePanel;
    private final StatisticsPanel statisticsPanel;

    public MainFrame() {
        setTitle("班级图书角借阅管理系统");
        setSize(1100, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("微软雅黑", Font.PLAIN, 14));

        bookPanel = new BookPanel();
        studentPanel = new StudentPanel();
        borrowPanel = new BorrowPanel();
        overduePanel = new OverduePanel();
        statisticsPanel = new StatisticsPanel();

        tabbedPane.addTab("图书管理", bookPanel);
        tabbedPane.addTab("学生管理", studentPanel);
        tabbedPane.addTab("借阅管理", borrowPanel);
        tabbedPane.addTab("超期提醒", overduePanel);
        tabbedPane.addTab("统计分析", statisticsPanel);

        add(tabbedPane, BorderLayout.CENTER);

        // 初始化各模块控制器
        BookController bookController = new BookController(bookPanel);
        bookPanel.setBookController(bookController);

        new StudentController(studentPanel);

        BorrowController borrowController = new BorrowController(borrowPanel, bookPanel);
        borrowPanel.setBorrowController(borrowController);

        StatisticsController statisticsController = new StatisticsController(overduePanel, statisticsPanel);
        overduePanel.setStatisticsController(statisticsController);
        statisticsPanel.setStatisticsController(statisticsController);

        // 切换标签页时自动刷新数据
        tabbedPane.addChangeListener(e -> {
            int index = tabbedPane.getSelectedIndex();
            switch (index) {
                case 0 -> bookController.refreshTable();
                case 2 -> borrowPanel.refreshData();
                case 3 -> overduePanel.refreshData();
                case 4 -> statisticsPanel.refreshData();
                default -> { }
            }
        });
    }
}
