package com.trivia.features.tokens;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TokensRepository extends JpaRepository<SessionToken, String> {

    /**
     * Deletes all tokens whose {@code lastUsed} epoch-second is strictly below
     * {@code threshold}. Called passively on every token endpoint response to
     * keep the table from growing unboundedly.
     */
    @Modifying
    @Query("DELETE FROM SessionToken t WHERE t.lastUsed < :threshold")
    void deleteExpiredTokens(@Param("threshold") Long threshold);
}
