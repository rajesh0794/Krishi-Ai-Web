package com.krishiai.backend.security;

import com.krishiai.backend.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(AppProperties properties) {
        String raw = properties.getJwtSecret() == null ? "krishi-ai-jwt-secret" : properties.getJwtSecret();
        byte[] keyBytes;
        try {
            keyBytes = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            keyBytes = raw.getBytes(StandardCharsets.UTF_8);
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(String id, String role, String name, String email) {
        return buildToken(id, role, name, email, Duration.ofDays(7));
    }

    public String generateRefreshToken(String id) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(id)
                .claim("id", id)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofDays(30))))
                .signWith(key)
                .compact();
    }

    private String buildToken(String id, String role, String name, String email, Duration ttl) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(id)
                .claims(Map.of(
                        "id", id,
                        "role", role == null ? "farmer" : role,
                        "name", name == null ? "" : name,
                        "email", email == null ? "" : email
                ))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    public Claims parseAndVerify(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
