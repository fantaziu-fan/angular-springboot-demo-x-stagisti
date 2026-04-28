package com.trivia.core.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLE  = "role";

    private final SecretKey signingKey;
    private final long accessExpiryMs;
    private final long refreshExpiryMs;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-expiry-ms}") long accessExpiryMs,
            @Value("${app.jwt.refresh-expiry-ms}") long refreshExpiryMs
    ) {
        // JJWT 0.12.x requires a key of at least 256 bits for HS256.
        this.signingKey      = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiryMs  = accessExpiryMs;
        this.refreshExpiryMs = refreshExpiryMs;
    }

    /**
     * Generates an HS256-signed access token (15 min by default).
     * Claims: sub = userId (as string), email, role (lowercase).
     */
    public String generateAccessToken(Long userId, String email, Role role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_ROLE, role.name().toLowerCase())
                .issuedAt(new Date(now))
                .expiration(new Date(now + accessExpiryMs))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Generates an HS256-signed refresh token (7 days by default).
     * Same claim structure as the access token; distinguished only by its longer expiry.
     * The raw JWT string is used as PK in the refresh_tokens table.
     */
    public String generateRefreshToken(Long userId, String email, Role role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_ROLE, role.name().toLowerCase())
                .issuedAt(new Date(now))
                .expiration(new Date(now + refreshExpiryMs))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Validates the token signature and expiry, then returns all claims.
     * Throws JwtException (or sub-types) if invalid — callers decide how to respond.
     */
    public Claims validateAndExtract(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Convenience: extract userId from a pre-validated claims object. */
    public Long extractUserId(Claims claims) {
        return Long.valueOf(claims.getSubject());
    }

    public String extractEmail(Claims claims) {
        return claims.get(CLAIM_EMAIL, String.class);
    }

    public Role extractRole(Claims claims) {
        String raw = claims.get(CLAIM_ROLE, String.class);
        return Role.valueOf(raw.toUpperCase());
    }

    public long getAccessExpiryMs()  { return accessExpiryMs; }
    public long getRefreshExpiryMs() { return refreshExpiryMs; }
}
