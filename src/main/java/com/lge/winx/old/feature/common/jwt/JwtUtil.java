package com.lge.winx.old.feature.common.jwt;

import com.lge.winx.account.user.persistence.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Slf4j
@Component
public class JwtUtil {
    
    private static final int MIN_KEY_LENGTH_BYTES = 32; // 256 bits minimum for HMAC-SHA256

    @Value("${jwt.secret:your-secret-key-change-this-in-production-minimum-256-bits}")
    private String secret;

    @Value("${jwt.expiration:600000}") // 10 minutes default
    private Long expiration;

    private SecretKey signingKey;

    @jakarta.annotation.PostConstruct
    public void init() {
        // Initialize JWT secret
        // Enforce that default placeholder secret cannot be used in production
        if (secret != null && secret.contains("your-secret-key-change-this")) {
            String errorMessage = "JWT secret key is using the default placeholder value. " +
                    "This is not allowed for security reasons. " +
                    "Please configure a strong, unique secret key in application.yml or via JWT_SECRET environment variable. " +
                    "Minimum 32 bytes (256 bits) required for HMAC-SHA256.";
            log.error("[JwtUtil] Security violation: {}", errorMessage);
            throw new IllegalStateException(errorMessage);
        }
        this.signingKey = getSigningKey();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        // HMAC-SHA256 requires minimum 256 bits (32 bytes) for cryptographic security
        if (keyBytes.length < MIN_KEY_LENGTH_BYTES) {
            String errorMessage = String.format(
                "JWT secret key is too short: %d bytes. Minimum required: %d bytes (256 bits) for HMAC-SHA256. " +
                "Please configure a strong secret key in application.yml or via JWT_SECRET environment variable.",
                keyBytes.length, MIN_KEY_LENGTH_BYTES);
            log.error("[JwtUtil] Security violation: {}", errorMessage);
            throw new IllegalArgumentException(errorMessage);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(String userId, String sessionId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("sessionId", sessionId);
        return createToken(claims, userId);
    }

    public String generateToken(User user, String sessionId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("sessionId", sessionId);
        claims.put("name", user.getUserName());
        claims.put("email", user.getMailAddr());
        return createToken(claims, String.valueOf(user.getIfUserId()));
    }

    private String createToken(Map<String, Object> claims, String subject) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        // Use signingKey for consistency
        SecretKey key = signingKey != null ? signingKey : getSigningKey();
        String token = Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
        return token;
    }

    public String extractUserId(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractSessionId(String token) {
        return extractClaim(token, claims -> claims.get("sessionId", String.class));
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        try {
            // Use signingKey for consistency
            SecretKey key = signingKey != null ? signingKey : getSigningKey();
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims;
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    public Boolean isTokenExpired(String token) {
        try {
            return extractExpiration(token).before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    public Boolean validateToken(String token, String userId) {
        try {
            final String extractedUserId = extractUserId(token);
            return (extractedUserId.equals(userId) && !isTokenExpired(token));
        } catch (Exception e) {
            return false;
        }
    }

    public Long getExpirationTime() {
        return expiration;
    }
}
