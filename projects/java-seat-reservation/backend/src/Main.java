import com.sun.net.httpserver.HttpServer;
import handler.ApiHandler;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * 校园自习室座位预约系统 - 后端启动入口
 * 使用 Java 内置 HttpServer，监听 8080 端口
 */
public class Main {

    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new ApiHandler());
        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        System.out.println("========================================");
        System.out.println("  校园自习室座位预约系统 后端已启动");
        System.out.println("  服务地址: http://localhost:" + port);
        System.out.println("  API 前缀: /api");
        System.out.println("========================================");
        System.out.println("请用浏览器打开 frontend/login.html");
        System.out.println("按 Ctrl+C 停止服务");
    }
}
