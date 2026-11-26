package com.blog.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

/**
 * JWT 令牌的签发与解析。
 */
@Component
public class JwtTokenUtil {

    private final Key key;

    private final long expireSeconds;

    public JwtTokenUtil(@Value("${blog.jwt.secret}") String secret,
                        @Value("${blog.jwt.expire-seconds:7200}") long expireSeconds) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireSeconds;
    }

    /**
     * 依据用户标识、用户名与角色签发令牌。
     */
    public String createToken(Long userId, String username, Integer role) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireSeconds * 1000);
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .setIssuedAt(now)
                .setExpiration(expiration)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析并校验令牌，签名错误或过期时抛出异常。
     */
    public Claims parse(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 令牌剩余有效秒数，用于写入黑名单时的过期时间。
     */
    public long getRemainingSeconds(String token) {
        try {
            Date expiration = parse(token).getExpiration();
            return Math.max(1, (expiration.getTime() - System.currentTimeMillis()) / 1000);
        } catch (Exception e) {
            return 1;
        }
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
