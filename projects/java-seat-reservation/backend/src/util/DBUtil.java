package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * 数据库连接工具类
 * 使用 JDBC 连接 MySQL 8.0
 */
public class DBUtil {

    private static final String URL = System.getenv().getOrDefault("SEAT_DB_URL", "jdbc:mysql://localhost:3306/study_room_system?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true");
    private static final String USER = System.getenv().getOrDefault("SEAT_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("SEAT_DB_PASSWORD", "");

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL 驱动加载失败", e);
        }
    }

    /** 获取数据库连接 */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
