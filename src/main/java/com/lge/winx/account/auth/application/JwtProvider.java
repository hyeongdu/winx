package com.lge.winx.account.auth.application;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import javax.crypto.SecretKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JwtProvider {

    private static final int MIN_KEY_LENGTH_BYTES = 32;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration:3600000}")
    private long expiration;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpiration;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        if (secret != null && secret.contains("your-secret-key-change-this")) {
            String errorMessage = "JWT secret key is using the default placeholder value. "
                    + "Please configure a strong, unique secret key via JWT_SECRET environment variable. "
                    + "Minimum 32 bytes (256 bits) required for HMAC-SHA256.";
            log.error("[JwtProvider] Security violation: {}", errorMessage);
            throw new IllegalStateException(errorMessage);
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_KEY_LENGTH_BYTES) {
            String errorMessage = String.format(
                    "JWT secret key is too short: %d bytes. Minimum required: %d bytes.",
                    keyBytes.length, MIN_KEY_LENGTH_BYTES);
            log.error("[JwtProvider] Security violation: {}", errorMessage);
            throw new IllegalArgumentException(errorMessage);
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        log.info("[JwtProvider] Access token expiration: {}ms ({}s)", expiration, expiration / 1000);
        log.info("[JwtProvider] Refresh token expiration: {}ms ({}s)", refreshExpiration, refreshExpiration / 1000);
    }

    public String generateToken(String userId, String sessionId) {
        return buildToken(userId, sessionId, expiration, Map.of());
    }

    public String generateToken(String userId, String sessionId, Map<String, Object> extraClaims) {
        return buildToken(userId, sessionId, expiration, extraClaims);
    }

    public String generateRefreshToken(String userId, String sessionId) {
        return buildToken(userId, sessionId, refreshExpiration, Map.of());
    }

    public String generateRefreshToken(String userId, String sessionId, Map<String, Object> extraClaims) {
        return buildToken(userId, sessionId, refreshExpiration, extraClaims);
    }

    private String buildToken(String userId, String sessionId, long expirationMs, Map<String, Object> extraClaims) {
        Instant now = Instant.now();
        Map<String, Object> claims = new HashMap<>(extraClaims);
        claims.put("sessionId", sessionId);
        return Jwts.builder()
                .claims(claims)
                .subject(userId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey)
                .compact();
    }

    public String extractUserId(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractSessionId(String token) {
        return extractClaim(token, claims -> claims.get("sessionId", String.class));
    }

    public Instant extractExpiration(String token) {
        return extractClaim(token, claims -> claims.getExpiration().toInstant());
    }

    public boolean isTokenExpired(String token) {
        try {
            return extractExpiration(token).isBefore(Instant.now());
        } catch (Exception e) {
            return true;
        }
    }

    public boolean validateToken(String token, String userId) {
        try {
            return extractUserId(token).equals(userId) && !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    public long getExpiration() {
        return expiration;
    }

    public long getRefreshExpiration() {
        return refreshExpiration;
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException e) {
            log.error("[JwtProvider] Token parsing failed: {}", e.getMessage());
            throw e;
        }
    }
}
