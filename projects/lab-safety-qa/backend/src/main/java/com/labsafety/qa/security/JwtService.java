package com.labsafety.qa.security;

import com.labsafety.qa.auth.entity.SysUser;
import com.labsafety.qa.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey key;
    private final AppProperties properties;

    public JwtService(AppProperties properties) {
        this.properties = properties;
        byte[] bytes = properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public TokenInfo generate(SysUser user) {
        Instant now = Instant.now();
        long expiresIn;
        if ("ADMIN".equals(user.getRoleCode())) {
            expiresIn = properties.getJwt().getAdminExpireHours() * 3600L;
        } else {
            expiresIn = properties.getJwt().getUserExpireDays() * 86400L;
        }
        Instant expiration = now.plus(expiresIn, ChronoUnit.SECONDS);
        String jti = UUID.randomUUID().toString().replace("-", "");
        String token = Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .claim("nickname", user.getNickname())
                .claim("role", user.getRoleCode())
                .id(jti)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(key)
                .compact();
        return new TokenInfo(token, expiresIn, jti, expiration.toEpochMilli());
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .clockSkewSeconds(30)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public UserPrincipal principal(String token) {
        Claims claims = parse(token);
        return new UserPrincipal(
                Long.valueOf(claims.getSubject()),
                claims.get("username", String.class),
                claims.get("nickname", String.class),
                claims.get("role", String.class),
                claims.getId(),
                claims.getExpiration().getTime()
        );
    }

    public record TokenInfo(String token, long expiresIn, String jti, long expiration) {
    }
}
