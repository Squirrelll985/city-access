package com.bs.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * 数据库工具类：读取 db.properties，统一获取连接与释放资源。
 * 数据访问层（DAO）只通过本类获得 Connection，便于集中管理数据库参数。
 */
public final class DBUtil {

    private static final String URL;
    private static final String USERNAME;
    private static final String PASSWORD;

    static {
        String url = null;
        String username = null;
        String password = null;
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new IllegalStateException("类路径下未找到数据库配置文件 db.properties");
            }
            Properties props = new Properties();
            props.load(in);
            String driver = props.getProperty("jdbc.driver", "com.mysql.cj.jdbc.Driver").trim();
            Class.forName(driver);
            url = System.getenv().getOrDefault("DB_URL", props.getProperty("jdbc.url"));
            username = System.getenv().getOrDefault("DB_USERNAME", "root");
            password = System.getenv("DB_PASSWORD");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("未找到 MySQL 驱动，请检查 pom.xml 依赖：" + e.getMessage());
        } catch (Exception e) {
            throw new ExceptionInInitializerError("数据库配置加载失败：" + e.getMessage());
        }
        URL = url;
        USERNAME = username;
        PASSWORD = password;
    }

    private DBUtil() {
    }

    /**
     * 获取数据库连接。
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }

    /**
     * 依次关闭结果集、语句对象和连接，忽略空值。
     */
    public static void close(ResultSet rs, Statement stmt, Connection conn) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ignored) {
                // 关闭异常不影响主流程
            }
        }
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException ignored) {
                // 忽略
            }
        }
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // 忽略
            }
        }
    }

    /**
     * 关闭语句对象和连接。
     */
    public static void close(Statement stmt, Connection conn) {
        close(null, stmt, conn);
    }
}
