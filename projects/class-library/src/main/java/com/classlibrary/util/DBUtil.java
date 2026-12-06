package com.classlibrary.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * 数据库连接工具类
 * 负责获取和关闭 JDBC 连接
 */
public class DBUtil {

    private static final String URL = System.getenv().getOrDefault("CLASS_LIBRARY_DB_URL",
            "jdbc:mysql://localhost:3306/class_library_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8");
    private static final String USERNAME = System.getenv().getOrDefault("CLASS_LIBRARY_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("CLASS_LIBRARY_DB_PASSWORD", "");

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL 驱动加载失败", e);
        }
    }

    /**
     * 获取数据库连接
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }

    /**
     * 关闭连接
     */
    public static void close(AutoCloseable... resources) {
        if (resources == null) {
            return;
        }
        for (AutoCloseable resource : resources) {
            if (resource != null) {
                try {
                    resource.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 测试数据库连接是否正常
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
