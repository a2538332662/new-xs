package com.clashcube.api.admin.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AdminJwtService {
  private final SecretKey key;
  private final String issuer;
  private final long ttlSeconds;

  public AdminJwtService(
      @Value("${app.admin.jwt.secret}") String secret,
      @Value("${app.admin.jwt.issuer}") String issuer,
      @Value("${app.admin.jwt.ttl-seconds}") long ttlSeconds
  ) {
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.issuer = issuer;
    this.ttlSeconds = ttlSeconds;
  }

  public String createToken(long adminUserId, String email) {
    Instant now = Instant.now();
    return Jwts.builder()
        .issuer(issuer)
        .subject(Long.toString(adminUserId))
        .claim("email", email)
        .claim("type", "admin")
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusSeconds(ttlSeconds)))
        .signWith(key)
        .compact();
  }

  public AdminJwtUser parse(String token) {
    var claims = Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();
    long id = Long.parseLong(claims.getSubject());
    String email = claims.get("email", String.class);
    String type = claims.get("type", String.class);
    if (!"admin".equals(type)) throw new IllegalArgumentException("not admin token");
    return new AdminJwtUser(id, email);
  }
}

