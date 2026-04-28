package com.trivia.features.backoffice.login;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    /**
     * Bulk-delete all refresh tokens for a user (used as logout fallback
     * when the refresh_token cookie is absent).
     * Bulk JPQL delete avoids the SELECT + per-row delete of derived queries.
     */
    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    /**
     * Passive cleanup: remove tokens that have already expired.
     * Called at login time to keep the table tidy without a scheduler.
     */
    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiresAt < :now")
    void deleteExpiredBefore(@Param("now") long now);
}
