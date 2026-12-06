package com.minnan.donation.security;

import com.minnan.donation.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  private final AppProperties appProperties;

  public JwtService(AppProperties appProperties) {
    this.appProperties = appProperties;
  }

  private SecretKey key() {
    byte[] bytes = appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
    return Keys.hmacShaKeyFor(bytes);
  }

  public String createToken(String username, Long userId, String role) {
    long exp = appProperties.getJwt().getExpirationMs();
    Date now = new Date();
    return Jwts.builder()
        .subject(username)
        .claim("uid", userId)
        .claim("role", role)
        .issuedAt(now)
        .expiration(new Date(now.getTime() + exp))
        .signWith(key())
        .compact();
  }

  public Claims parse(String token) {
    return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
  }

  public String username(String token) {
    return parse(token).getSubject();
  }
}
