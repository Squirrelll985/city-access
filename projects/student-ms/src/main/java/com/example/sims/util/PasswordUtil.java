package com.example.sims.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * 密码工具类
 * <p>
 * 数据库中不保存明文密码，而是保存"盐值 + SHA-256(盐值 + 明文)"的十六进制字符串。
 * 即使是同一个密码，不同用户由于盐值不同，加密后的结果也不相同，
 * 这样即使数据库被泄露，攻击者也很难通过彩虹表还原出原始密码。
 */
public final class PasswordUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /** 生成 16 位十六进制随机盐值 */
    public static String createSalt() {
        byte[] bytes = new byte[8];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    /** 计算加盐哈希 */
    public static String encrypt(String rawPassword, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((salt + rawPassword).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("密码加密失败", e);
        }
    }

    /** 校验密码是否正确 */
    public static boolean matches(String rawPassword, String salt, String encrypted) {
        if (rawPassword == null || salt == null || encrypted == null) {
            return false;
        }
        return encrypt(rawPassword, salt).equalsIgnoreCase(encrypted);
    }
}
