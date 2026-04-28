package com.trivia.features.categories;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response body for GET /api_count?category={id}.
 *
 * Matches the Open Trivia DB format:
 * {
 *   "category_id": 9,
 *   "category_question_count": {
 *     "total_question_count": 179,
 *     "total_easy_question_count": 70,
 *     "total_medium_question_count": 81,
 *     "total_hard_question_count": 28
 *   }
 * }
 */
public record CategoryCountResponse(
        @JsonProperty("category_id")             Long categoryId,
        @JsonProperty("category_question_count") QuestionCountDto categoryQuestionCount
) {}
