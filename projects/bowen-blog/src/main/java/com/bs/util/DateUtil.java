package com.bs.util;

import java.sql.Date;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;

/**
 * 日期格式化工具类，供 JSP 页面和 Servlet 共用。
 */
public final class DateUtil {

    private static final String DATE_PATTERN = "yyyy-MM-dd";
    private static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm";

    private DateUtil() {
    }

    /** 格式化为 yyyy-MM-dd */
    public static String formatDate(java.util.Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat(DATE_PATTERN).format(date);
    }

    /** 格式化为 yyyy-MM-dd HH:mm */
    public static String formatDateTime(java.util.Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat(DATETIME_PATTERN).format(date);
    }

    /** 格式化为 yyyy-MM-dd HH:mm:ss */
    public static String formatDateTimeSec(java.util.Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }

    /** 解析 yyyy-MM-dd，失败返回 null */
    public static Date parseDate(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            SimpleDateFormat format = new SimpleDateFormat(DATE_PATTERN);
            format.setLenient(false);
            return new Date(format.parse(text.trim()).getTime());
        } catch (ParseException e) {
            return null;
        }
    }

    /** 当前时间 */
    public static Timestamp now() {
        return new Timestamp(System.currentTimeMillis());
    }

    /** 当前日期字符串 */
    public static String today() {
        return new SimpleDateFormat(DATE_PATTERN).format(new java.util.Date());
    }
}
