package com.erp.security.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Component
public class JwtUtil {

    // Inject secret from application.properties, with a fallback default for dev
    @Value("${jwt.secret:defaultSecretKeyWithAtLeast256BitsLengthForHmacSha256!@#}")
    private String secretString;

    // Default expiration: 24 hours
    @Value("${jwt.expiration:86400000}")
    private long expirationMs;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        if (secretString.length() < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 characters long to comply with HMAC-SHA256 requirements.");
        }
        this.secretKey = Keys.hmacShaKeyFor(secretString.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Generate a token given a username and a list of roles.
     */
    public String generateToken(String username, List<String> roles) {
        return generateToken(username, roles, null);
    }

    public String generateToken(String username, List<String> roles, UUID locationId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        var builder = Jwts.builder()
                .subject(username)
                .claim("roles", roles);

        if (locationId != null) {
            builder.claim("locationId", locationId.toString());
        }

        return builder
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(secretKey)
                .compact();
    }

    /**
     * Extract the username from a token.
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extract the roles from a token.
     */
    @SuppressWarnings("unchecked")
    public List<String> extractRoles(String token) {
        return extractClaim(token, claims -> claims.get("roles", List.class));
    }

    /**
     * Extract the locationId from a token.
     */
    public UUID extractLocationId(String token) {
        String locationStr = extractClaim(token, claims -> claims.get("locationId", String.class));
        return locationStr != null ? UUID.fromString(locationStr) : null;
    }

    /**
     * Validate the token signature and expiration.
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            // Logs could be added here for malformed, expired, or unsupported tokens
            return false;
        }
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
