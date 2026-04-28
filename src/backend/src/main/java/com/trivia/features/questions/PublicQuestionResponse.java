package com.trivia.features.questions;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Single-question entry in the GET /api response.
 * Field names match Open Trivia DB spec (snake_case).
 * The encode=base64 variant is built by the service before constructing this record.
 */
public record PublicQuestionResponse(
        String category,
        String type,
        String difficulty,
        String question,
        @JsonProperty("correct_answer")  String correctAnswer,
        @JsonProperty("incorrect_answers") List<String> incorrectAnswers
) {}
