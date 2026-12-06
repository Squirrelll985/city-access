package util;

import java.util.*;

/**
 * 简易 JSON 工具类
 * 不依赖第三方库，用于构建和解析简单 JSON
 */
public class JsonUtil {

    /** 构建成功响应 JSON */
    public static String success(Object data) {
        return "{\"code\":200,\"message\":\"success\",\"data\":" + toJson(data) + "}";
    }

    /** 构建成功响应（无数据） */
    public static String success() {
        return "{\"code\":200,\"message\":\"success\",\"data\":null}";
    }

    /** 构建错误响应 JSON */
    public static String error(String message) {
        return "{\"code\":500,\"message\":" + quote(message) + ",\"data\":null}";
    }

    /** 构建错误响应（自定义状态码） */
    public static String error(int code, String message) {
        return "{\"code\":" + code + ",\"message\":" + quote(message) + ",\"data\":null}";
    }

    /** 将对象转为 JSON 字符串 */
    public static String toJson(Object obj) {
        if (obj == null) return "null";
        if (obj instanceof String) return quote((String) obj);
        if (obj instanceof Number || obj instanceof Boolean) return obj.toString();
        if (obj instanceof Map) return mapToJson((Map<?, ?>) obj);
        if (obj instanceof List) return listToJson((List<?>) obj);
        if (obj instanceof int[]) return Arrays.toString((int[]) obj);
        return quote(obj.toString());
    }

    /** 从 JSON 字符串中提取字符串字段值 */
    public static String getString(String json, String key) {
        String pattern = "\"" + key + "\"";
        int idx = json.indexOf(pattern);
        if (idx < 0) return null;
        int colon = json.indexOf(':', idx);
        if (colon < 0) return null;
        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        if (start >= json.length()) return null;
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return end > start ? json.substring(start + 1, end) : null;
        }
        int end = start;
        while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') end++;
        return json.substring(start, end).trim();
    }

    /** 从 JSON 字符串中提取整数字段值 */
    public static Integer getInt(String json, String key) {
        String val = getString(json, key);
        if (val == null) {
            String pattern = "\"" + key + "\"";
            int idx = json.indexOf(pattern);
            if (idx < 0) return null;
            int colon = json.indexOf(':', idx);
            if (colon < 0) return null;
            int start = colon + 1;
            while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
            int end = start;
            while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) end++;
            try {
                return Integer.parseInt(json.substring(start, end).trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 从 JSON 字符串中提取长整数字段值 */
    public static Long getLong(String json, String key) {
        String val = getString(json, key);
        if (val == null) {
            String pattern = "\"" + key + "\"";
            int idx = json.indexOf(pattern);
            if (idx < 0) return null;
            int colon = json.indexOf(':', idx);
            if (colon < 0) return null;
            int start = colon + 1;
            while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
            int end = start;
            while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) end++;
            try {
                return Long.parseLong(json.substring(start, end).trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        try {
            return Long.parseLong(val);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String mapToJson(Map<?, ?> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append(quote(String.valueOf(entry.getKey()))).append(":").append(toJson(entry.getValue()));
        }
        sb.append("}");
        return sb.toString();
    }

    private static String listToJson(List<?> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(toJson(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    private static String quote(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }
}
