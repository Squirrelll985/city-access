package com.supermarket.forecast.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 口令摘要工具。数据库中仅保存加盐摘要，不保存明文。
 */
public final class PasswordUtil {

    private static final String SALT = "SMKT@2026";

    private PasswordUtil() {
    }

    public static String encrypt(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((SALT + raw).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xFF);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("摘要算法不可用", e);
        }
    }

    public static boolean matches(String raw, String encrypted) {
        return encrypt(raw).equals(encrypted);
    }
}
