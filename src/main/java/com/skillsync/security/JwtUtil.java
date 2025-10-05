package com.skillsync.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.Map;

/**
 * Robust JwtUtil:
 *  - Provides defaults for @Value placeholders so Spring context won't fail on missing properties.
 *  - Ensures a valid HS256 key by hashing/padding the configured secret when it's too short.
 *  - Minimal, drop-in replacement for your existing JwtUtil.
 */
@Component
public class JwtUtil {

    // Provide safe defaults so missing entries won't break placeholder resolution during tests.
    @Value("${app.jwt.secret:change-me-test-secret-change-me-test-secret-please-change-this-123456}")
    private String jwtSecret;

    @Value("${app.jwt.access-token-expiration-minutes:15}")
    private long accessTokenExpirationMinutes;

    @Value("${app.jwt.refresh-token-expiration-days:7}")
    private long refreshTokenExpirationDays;

    private Key key;

    @PostConstruct
    public void init() {
        // Ensure the key is a valid length for HS256 (256-bit min). If jwtSecret is too short,
        // derive a 256-bit key by hashing the secret with SHA-256.
        try {
            byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
            if (keyBytes.length < 32) {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                keyBytes = md.digest(keyBytes);
            }
            this.key = Keys.hmacShaKeyFor(keyBytes);
        } catch (NoSuchAlgorithmException ex) {
            // Fallback: if SHA-256 not available (very unlikely), use bytes and hope length is ok
            this.key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        }
    }

    public String generateAccessToken(String username, Map<String, Object> claims) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + accessTokenExpirationMinutes * 60L * 1000L);
        return Jwts.builder()
                .setSubject(username)
                .addClaims(claims == null ? Map.of() : claims)
                .setIssuedAt(now)
                .setExpiration(exp)
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(String username) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + refreshTokenExpirationDays * 24L * 60L * 60L * 1000L);
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(now)
                .setExpiration(exp)
                .signWith(key)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
            return true;
        } catch (JwtException ex) {
            return false;
        }
    }

    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
        return claims.getSubject();
    }

    public long getRefreshTokenExpiryDays() {
        return refreshTokenExpirationDays;
    }
}
