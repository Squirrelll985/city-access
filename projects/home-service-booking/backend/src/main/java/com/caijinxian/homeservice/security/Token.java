package com.caijinxian.homeservice.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Component
public class Token {
    private final Key key = Keys.hmacShaKeyFor("home-service-demo-secret-please-change".getBytes(StandardCharsets.UTF_8));
    public String create(Long id, String role) {
        Date now = new Date();
        return Jwts.builder().setSubject(String.valueOf(id)).claim("role", role).setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + 86400000L)).signWith(key, SignatureAlgorithm.HS256).compact();
    }
    public Claims parse(String token) { return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody(); }
}
