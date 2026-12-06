package com.material.platform.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import java.util.List;

@Component
public class JwtUtil {

    @Value("${material.jwt.secret}")
    private String secret;

    @Value("${material.jwt.expire-minutes}")
    private long expireMinutes;

    private SecretKey key() {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(secret.getBytes(StandardCharsets.UTF_8));
            return Keys.hmacShaKeyFor(hash);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public String createToken(Long userId, String username, List<String> roles) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + expireMinutes * 60 * 1000);
        return Jwts.builder()
                .subject(username)
                .claim("uid", userId)
                .claim("roles", String.join(",", roles))
                .issuedAt(now)
                .expiration(exp)
                .signWith(key())
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long getUserId(Claims claims) {
        Object uid = claims.get("uid");
        if (uid instanceof Number n) {
            return n.longValue();
        }
        return null;
    }

    public List<String> getRoles(Claims claims) {
        String r = claims.get("roles", String.class);
        if (r == null || r.isEmpty()) {
            return List.of();
        }
        return List.of(r.split(","));
    }
}
