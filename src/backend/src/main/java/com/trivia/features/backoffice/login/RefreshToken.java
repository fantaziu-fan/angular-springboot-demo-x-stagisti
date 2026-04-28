package com.trivia.features.backoffice.login;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Persistent record of an issued refresh token.
 *
 * Table: refresh_tokens
 *   token      TEXT PRIMARY KEY   — the raw JWT string
 *   user_id    INTEGER NOT NULL   — FK to users.id (stored as plain Long, no navigation needed)
 *   expires_at INTEGER NOT NULL   — epoch seconds; authoritative expiry for rotation logic
 *   created_at INTEGER NOT NULL   — epoch seconds
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    /** The JWT string itself is the PK — no surrogate key needed. */
    @Id
    private String token;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "expires_at", nullable = false)
    private Long expiresAt;

    @Column(name = "created_at", nullable = false)
    private Long createdAt;

    public String getToken()             { return token; }
    public void   setToken(String token) { this.token = token; }

    public Long getUserId()              { return userId; }
    public void setUserId(Long userId)   { this.userId = userId; }

    public Long getExpiresAt()                { return expiresAt; }
    public void setExpiresAt(Long expiresAt)  { this.expiresAt = expiresAt; }

    public Long getCreatedAt()                { return createdAt; }
    public void setCreatedAt(Long createdAt)  { this.createdAt = createdAt; }
}
