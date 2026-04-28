package com.trivia.features.categories;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Per-category question count breakdown by difficulty.
 *
 * Used both in CategoryCountResponse (GET /api_count) and GlobalCountResponse
 * (GET /api_count_global) to represent the same shape of data.
 *
 * Matches the Open Trivia DB naming:
 * { "total_question_count": 179, "total_easy_question_count": 70, ... }
 */
public record QuestionCountDto(
        @JsonProperty("total_question_count")        long totalQuestionCount,
        @JsonProperty("total_easy_question_count")   long totalEasyQuestionCount,
        @JsonProperty("total_medium_question_count") long totalMediumQuestionCount,
        @JsonProperty("total_hard_question_count")   long totalHardQuestionCount
) {}
