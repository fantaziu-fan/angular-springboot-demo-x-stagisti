package com.trivia.features.tokens;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Represents a session token used to track which questions have already been
 * served to a given client session (Open Trivia DB token semantics).
 *
 * <p>PK is the UUID token string itself — no surrogate key needed.
 * {@code servedIds} is stored as a JSON array string, e.g. {@code "[1,3,42]"}.
 * Timestamps are epoch seconds (Long) to stay compatible with SQLite INTEGER.
 */
@Entity
@Table(name = "tokens")
public class SessionToken {

    @Id
    private String token;

    /** JSON array of question IDs already served, e.g. {@code "[1,3,42]"}. */
    @Column(name = "served_ids", columnDefinition = "TEXT", nullable = false)
    private String servedIds;

    @Column(name = "created_at", nullable = false)
    private Long createdAt;

    @Column(name = "last_used", nullable = false)
    private Long lastUsed;

    // --- Getters / Setters ---

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getServedIds() {
        return servedIds;
    }

    public void setServedIds(String servedIds) {
        this.servedIds = servedIds;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Long getLastUsed() {
        return lastUsed;
    }

    public void setLastUsed(Long lastUsed) {
        this.lastUsed = lastUsed;
    }
}
