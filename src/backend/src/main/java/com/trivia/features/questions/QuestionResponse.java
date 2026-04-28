package com.trivia.features.questions;

import java.util.List;

/**
 * Response DTO for admin endpoints (GET/POST/PUT /admin/questions).
 * category is a nested object matching the FE AdminQuestion interface shape.
 * incorrectAnswers is already deserialised from the JSON-string stored in DB.
 */
public record QuestionResponse(
        Long id,
        CategoryInfo category,
        QuestionType type,
        Difficulty difficulty,
        String question,
        String correctAnswer,
        List<String> incorrectAnswers
) {
    /** Nested category projection — mirrors FE AdminQuestion.category. */
    public record CategoryInfo(Long id, String name) {}
}
