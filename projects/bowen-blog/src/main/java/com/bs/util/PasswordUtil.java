package com.bs.util;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 密码工具类：采用“随机盐 + SHA-256”的方式保存密码摘要，数据库中不保存明文密码。
 */
public final class PasswordUtil {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtil() {
    }

    /**
     * 生成 16 字节随机盐值（32 位十六进制字符串）。
     */
    public static String newSalt() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return toHex(bytes);
    }

    /**
     * 计算密码摘要：SHA-256(salt + rawPassword)。
     */
    public static String encrypt(String rawPassword, String salt) {
        if (rawPassword == null) {
            rawPassword = "";
        }
        if (salt == null) {
            salt = "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update((salt + rawPassword).getBytes(StandardCharsets.UTF_8));
            return toHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256 算法", e);
        }
    }

    /**
     * 校验明文密码与数据库中的摘要是否匹配。
     */
    public static boolean matches(String rawPassword, String salt, String encrypted) {
        if (encrypted == null) {
            return false;
        }
        return encrypted.equalsIgnoreCase(encrypt(rawPassword, salt));
    }

    private static String toHex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xFF;
            chars[i * 2] = HEX[value >>> 4];
            chars[i * 2 + 1] = HEX[value & 0x0F];
        }
        return new String(chars);
    }

    /** 供测试或初始化数据使用：把普通字符串转为 UTF-8 字节串 */
    public static byte[] utf8(String text) throws UnsupportedEncodingException {
        return text.getBytes("UTF-8");
    }
}
