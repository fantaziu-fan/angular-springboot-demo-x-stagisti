package com.trivia.features.categories;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Response body for GET /api_category.
 *
 * Matches the Open Trivia DB format:
 * { "trivia_categories": [ {"id": 9, "name": "General Knowledge"}, ... ] }
 */
public record CategoryListResponse(
        @JsonProperty("trivia_categories") List<CategoryDto> triviaCategories
) {}
