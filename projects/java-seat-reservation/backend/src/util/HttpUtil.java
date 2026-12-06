package util;

import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * HTTP 请求/响应工具类
 * 处理跨域、读取请求体、发送 JSON 响应
 */
public class HttpUtil {

    /** 设置 CORS 响应头，允许跨域访问 */
    public static void setCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
    }

    /** 读取请求体为字符串 */
    public static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }

    /** 发送 JSON 响应 */
    public static void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        setCorsHeaders(exchange);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** 发送成功 JSON 响应 */
    public static void sendSuccess(HttpExchange exchange, Object data) throws IOException {
        sendJson(exchange, 200, JsonUtil.success(data));
    }

    /** 发送成功 JSON 响应（无数据） */
    public static void sendSuccess(HttpExchange exchange) throws IOException {
        sendJson(exchange, 200, JsonUtil.success());
    }

    /** 发送错误 JSON 响应 */
    public static void sendError(HttpExchange exchange, String message) throws IOException {
        sendJson(exchange, 200, JsonUtil.error(message));
    }

    /** 解析查询字符串为 Map */
    public static Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isEmpty()) return params;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                params.put(kv[0], kv[1]);
            }
        }
        return params;
    }

    /** 从 URI 路径中提取路径参数，如 /api/rooms/1/seats 中的 1 */
    public static String getPathSegment(String path, int index) {
        String[] segments = path.split("/");
        int count = 0;
        for (String seg : segments) {
            if (!seg.isEmpty()) {
                if (count == index) return seg;
                count++;
            }
        }
        return null;
    }
}
