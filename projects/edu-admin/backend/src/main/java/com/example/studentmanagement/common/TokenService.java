package com.example.studentmanagement.common;

import com.example.studentmanagement.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 轻量级 Token 服务：自研 HMAC-SHA256 签名令牌（无需引入 JWT 依赖）。
 * 令牌结构：base64url(id:username:role:expireAt) + "." + base64url(HMAC 签名)
 */
@Component
public class TokenService {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;
    private final long ttlMillis;

    public TokenService(@Value("${app.token.secret}") String secret,
                        @Value("${app.token.ttl-hours:12}") long ttlHours) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlMillis = Math.max(ttlHours, 1) * 3600_000L;
    }

    public String create(User user) {
        long expireAt = System.currentTimeMillis() + ttlMillis;
        String payload = user.getId() + ":" + user.getUsername() + ":" + user.getRole() + ":" + expireAt;
        String body = ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return body + "." + sign(body);
    }

    public AuthUser verify(String token) {
        if (token == null) throw new AuthException("请先登录");
        int dot = token.indexOf('.');
        if (dot <= 0 || dot == token.length() - 1) throw new AuthException("登录状态无效，请重新登录");
        String body = token.substring(0, dot);
        String signature = token.substring(dot + 1);
        if (!constantTimeEquals(sign(body), signature)) {
            throw new AuthException("登录状态无效，请重新登录");
        }
        String payload;
        try {
            payload = new String(DECODER.decode(body), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new AuthException("登录状态无效，请重新登录");
        }
        String[] parts = payload.split(":");
        if (parts.length != 4) throw new AuthException("登录状态无效，请重新登录");
        long expireAt;
        try {
            expireAt = Long.parseLong(parts[3]);
        } catch (NumberFormatException e) {
            throw new AuthException("登录状态无效，请重新登录");
        }
        if (System.currentTimeMillis() > expireAt) throw new AuthException("登录已过期，请重新登录");
        return new AuthUser(Long.valueOf(parts[0]), parts[1], parts[2]);
    }

    private String sign(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return ENCODER.encodeToString(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Token 签名失败", e);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return java.security.MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
