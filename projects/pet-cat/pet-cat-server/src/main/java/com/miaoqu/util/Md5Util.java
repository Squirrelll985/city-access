package com.miaoqu.util;

import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

/**
 * 密码摘要工具
 */
public class Md5Util {

    private Md5Util() {
    }

    /**
     * 对明文密码做 MD5 摘要，数据库中只保存摘要值
     */
    public static String encrypt(String raw) {
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }
}
