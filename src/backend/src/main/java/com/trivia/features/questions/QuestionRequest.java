package com.trivia.features.questions;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Request body for POST /admin/questions and PUT /admin/questions/{id}.
 * PUT is a full replace: all fields are required.
 * Jackson deserialises type/difficulty from lowercase strings via @JsonCreator on the enums.
 */
public record QuestionRequest(
        @NotNull Long categoryId,
        @NotNull QuestionType type,
        @NotNull Difficulty difficulty,
        @NotBlank String question,
        @NotBlank String correctAnswer,
        @NotEmpty List<@NotBlank String> incorrectAnswers
) {}
