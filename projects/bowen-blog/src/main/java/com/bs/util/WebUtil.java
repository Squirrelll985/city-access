package com.bs.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * Web 通用工具类：字符串处理、表单校验、HTML 转义、一次性提示消息等。
 */
public final class WebUtil {

    /** 会话中的一次性提示消息 */
    public static final String FLASH_MESSAGE = "flashMessage";
    /** 会话中的一次性提示是否为错误 */
    public static final String FLASH_ERROR = "flashError";

    private WebUtil() {
    }

    /** 去空格，null 转为空串 */
    public static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    /** 是否为空串或全空格 */
    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** 安全转 int，失败返回默认值 */
    public static int toInt(String value, int defaultValue) {
        if (isBlank(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** 安全转 Integer，失败返回 null */
    public static Integer toInteger(String value) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * HTML 转义，防止 XSS。文章正文为富文本，单独放行。
     */
    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&#39;");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 转义 JSON 字符串中的特殊字符。
     */
    public static String jsonEscape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    /** 获取客户端 IP */
    public static String getIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (!isBlank(ip) && !"unknown".equalsIgnoreCase(ip)) {
            int index = ip.indexOf(',');
            return index > 0 ? ip.substring(0, index).trim() : ip.trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (!isBlank(ip) && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }
        ip = request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(ip) ? "127.0.0.1" : ip;
    }

    /** 登录名：3-20 位字母、数字或下划线 */
    public static boolean isValidUsername(String username) {
        return username != null && username.matches("^[A-Za-z0-9_]{3,20}$");
    }

    /** 密码：6-20 位，不含空白字符 */
    public static boolean isValidPassword(String password) {
        return password != null && password.matches("^\\S{6,20}$");
    }

    /** 姓名：2-20 位中文、字母或间隔号 */
    public static boolean isValidRealName(String name) {
        return name != null && name.matches("^[\\u4e00-\\u9fa5A-Za-z·]{2,20}$");
    }

    /** 手机号：中国大陆 11 位 */
    public static boolean isValidPhone(String phone) {
        return phone != null && phone.matches("^1[3-9]\\d{9}$");
    }

    /** 邮箱 */
    public static boolean isValidEmail(String email) {
        return email != null && email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    }

    /** 微信号：5-20 位字母、数字、下划线或减号 */
    public static boolean isValidWechat(String wechat) {
        return wechat != null && wechat.matches("^[A-Za-z][A-Za-z0-9_-]{4,19}$");
    }

    /** 判断字符串是否为纯空白 HTML（用于富文本内容校验） */
    public static boolean isBlankHtml(String html) {
        if (html == null) {
            return true;
        }
        String text = html.replaceAll("<[^>]+>", "")
                .replace("&nbsp;", " ")
                .replace("\u00a0", " ")
                .trim();
        return text.isEmpty();
    }

    /** 设置一次性提示消息，重定向后由 header.jsp 显示并清除 */
    public static void flash(HttpSession session, String message, boolean error) {
        if (session != null) {
            session.setAttribute(FLASH_MESSAGE, message);
            session.setAttribute(FLASH_ERROR, error);
        }
    }

    /** 截取字符串，超出部分以省略号结尾 */
    public static String abbreviate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "…";
    }

    /** 去除 HTML 标签，用于列表摘要 */
    public static String stripHtml(String html) {
        if (html == null) {
            return "";
        }
        return html.replaceAll("<[^>]+>", " ").replace("&nbsp;", " ").replaceAll("\\s+", " ").trim();
    }
}
