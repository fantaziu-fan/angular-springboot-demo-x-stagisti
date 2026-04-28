package com.trivia.features.questions;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * One element of the JSON array accepted by POST /admin/import.
 * Matches the Open Trivia DB / seed.json flat record format (snake_case keys).
 */
public record ImportRecord(
        @JsonProperty("category_id")       int categoryId,
        @JsonProperty("category_name")     String categoryName,
        String type,
        String difficulty,
        String question,
        @JsonProperty("correct_answer")    String correctAnswer,
        @JsonProperty("incorrect_answers") List<String> incorrectAnswers
) {}
