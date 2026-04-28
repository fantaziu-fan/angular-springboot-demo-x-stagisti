package com.trivia.features.questions;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Questions data access.
 *
 * Strategy:
 * - Public GET /api  → native SQL (ORDER BY RANDOM() is not valid JPQL).
 *   Two variants: without / with NOT IN :servedIds.
 *   The service MUST NOT call findRandomExcluding with an empty list
 *   because NOT IN () is invalid SQL.
 * - GET /admin/questions → JpaSpecificationExecutor (dynamic predicates + Pageable).
 * - Count for token-empty detection → native SQL for consistency with filter logic.
 */
public interface QuestionsRepository extends JpaRepository<Question, Long>, JpaSpecificationExecutor<Question> {

    // -----------------------------------------------------------------------
    // Public API — random selection, no token / empty servedIds
    // -----------------------------------------------------------------------

    @Query(value = """
            SELECT * FROM questions
            WHERE (:categoryId IS NULL OR category_id = :categoryId)
              AND (:difficulty IS NULL OR difficulty   = :difficulty)
              AND (:type       IS NULL OR type         = :type)
            ORDER BY RANDOM()
            LIMIT :amount
            """, nativeQuery = true)
    List<Question> findRandom(
            @Param("categoryId") Long categoryId,
            @Param("difficulty") String difficulty,
            @Param("type") String type,
            @Param("amount") int amount
    );

    // -----------------------------------------------------------------------
    // Public API — random selection excluding already-served question IDs
    // Only call when servedIds is NON-EMPTY (NOT IN () is invalid SQL).
    // -----------------------------------------------------------------------

    @Query(value = """
            SELECT * FROM questions
            WHERE (:categoryId IS NULL OR category_id = :categoryId)
              AND (:difficulty IS NULL OR difficulty   = :difficulty)
              AND (:type       IS NULL OR type         = :type)
              AND id NOT IN (:servedIds)
            ORDER BY RANDOM()
            LIMIT :amount
            """, nativeQuery = true)
    List<Question> findRandomExcluding(
            @Param("categoryId") Long categoryId,
            @Param("difficulty") String difficulty,
            @Param("type") String type,
            @Param("amount") int amount,
            @Param("servedIds") List<Long> servedIds
    );

    // -----------------------------------------------------------------------
    // Token-empty detection: total questions matching current filters
    // -----------------------------------------------------------------------

    @Query(value = """
            SELECT COUNT(*) FROM questions
            WHERE (:categoryId IS NULL OR category_id = :categoryId)
              AND (:difficulty IS NULL OR difficulty   = :difficulty)
              AND (:type       IS NULL OR type         = :type)
            """, nativeQuery = true)
    long countFiltered(
            @Param("categoryId") Long categoryId,
            @Param("difficulty") String difficulty,
            @Param("type") String type
    );
}
