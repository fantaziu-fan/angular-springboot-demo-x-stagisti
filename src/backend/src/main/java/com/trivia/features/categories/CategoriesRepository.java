package com.trivia.features.categories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoriesRepository extends JpaRepository<Category, Long> {

    /**
     * Returns a single row with total + per-difficulty counts for one category.
     *
     * Native SQL is used deliberately to avoid importing the Question entity,
     * which would create a cross-feature dependency (isolation rule violation).
     *
     * Columns in Object[]: [total_count, easy_count, medium_count, hard_count]
     * COUNT(*) always returns a row (count = 0 when no questions match).
     * COALESCE on SUM handles the NULL-when-no-rows case for difficulty columns.
     */
    @Query(value = """
            SELECT
              COUNT(*)                                                              AS total_count,
              COALESCE(SUM(CASE WHEN difficulty = 'easy'   THEN 1 ELSE 0 END), 0) AS easy_count,
              COALESCE(SUM(CASE WHEN difficulty = 'medium' THEN 1 ELSE 0 END), 0) AS medium_count,
              COALESCE(SUM(CASE WHEN difficulty = 'hard'   THEN 1 ELSE 0 END), 0) AS hard_count
            FROM questions
            WHERE category_id = :categoryId
            """, nativeQuery = true)
    List<Object[]> findQuestionCountsByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * Returns one row per category that has at least one question.
     *
     * Columns in Object[]: [category_id, total_count, easy_count, medium_count, hard_count]
     * Categories with no questions are excluded (they produce no GROUP BY row).
     */
    @Query(value = """
            SELECT
              category_id,
              COUNT(*)                                                              AS total_count,
              COALESCE(SUM(CASE WHEN difficulty = 'easy'     THEN 1 ELSE 0 END), 0) AS easy_count,
              COALESCE(SUM(CASE WHEN difficulty = 'medium'   THEN 1 ELSE 0 END), 0) AS medium_count,
              COALESCE(SUM(CASE WHEN difficulty = 'hard'     THEN 1 ELSE 0 END), 0) AS hard_count,
              COALESCE(SUM(CASE WHEN type = 'multiple'       THEN 1 ELSE 0 END), 0) AS multiple_count,
              COALESCE(SUM(CASE WHEN type = 'boolean'        THEN 1 ELSE 0 END), 0) AS boolean_count
            FROM questions
            GROUP BY category_id
            ORDER BY category_id
            """, nativeQuery = true)
    List<Object[]> findGlobalCounts();
}
