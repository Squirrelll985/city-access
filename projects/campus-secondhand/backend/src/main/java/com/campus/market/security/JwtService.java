package com.campus.market.security;

import com.campus.market.model.UserAccount; import io.jsonwebtoken.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import java.util.Date;
@Service public class JwtService {
  @Value("${app.jwt-secret}") private String secret; @Value("${app.jwt-expiration-ms}") private long expiration;
  public String create(UserAccount u){ Date now=new Date(); return Jwts.builder().setSubject(u.getUsername()).claim("uid",u.getId()).claim("role",u.getRole()).setIssuedAt(now).setExpiration(new Date(now.getTime()+expiration)).signWith(SignatureAlgorithm.HS256,secret).compact(); }
  public Claims parse(String token){return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();}
}
