package hq.lastmakeup.design.springboot.util;

import org.apache.shiro.crypto.hash.SimpleHash;
import org.apache.shiro.util.ByteSource;

import java.util.UUID;

/**
 * 密码工具类：MD5 + 随机盐。
 * Shiro 的 SimpleHash 会把 password 和 salt 一起做 MD5，注册和登录校验保持一致。
 */
public final class Md5Util {

    private Md5Util() {
    }

    /**
     * 按 Shiro 的规则生成 MD5 密文。
     */
    public static String encode(String password, String salt) {
        return new SimpleHash("MD5", password, ByteSource.Util.bytes(salt), 1).toHex();
    }

    /**
     * 生成 8 位随机盐。
     */
    public static String randomSalt() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
