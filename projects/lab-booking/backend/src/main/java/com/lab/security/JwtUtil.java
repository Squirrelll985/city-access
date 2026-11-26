package com.lab.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import com.lab.config.JwtProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类：HS256 签名，claims 中携带 userId / role / username，默认 7 天有效
 */
@Component
public class JwtUtil {

    private final JwtProperties jwtProperties;
    private final SecretKey secretKey;

    public JwtUtil(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.secretKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成令牌
     */
    public String generateToken(Long userId, String username, String role) {
        Date now = new Date();
        long expireMillis = jwtProperties.getExpireDays() * 24L * 60L * 60L * 1000L;
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("userId", userId)
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMillis))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 解析令牌，签名不合法或已过期会抛出 JwtException
     */
    public LoginUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Object userIdValue = claims.get("userId");
        Long userId = userIdValue instanceof Number number ? number.longValue() : Long.valueOf(claims.getSubject());
        Object roleValue = claims.get("role");
        Object usernameValue = claims.get("username");
        String role = roleValue == null ? "STUDENT" : roleValue.toString();
        String username = usernameValue == null ? "" : usernameValue.toString();
        return new LoginUser(userId, username, role);
    }
}
