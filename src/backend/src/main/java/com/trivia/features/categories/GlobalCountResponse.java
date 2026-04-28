package com.trivia.features.categories;

import java.util.Map;

/**
 * Response body for GET /api_count_global.
 *
 * Matches the Open Trivia DB structure (adapted: difficulty breakdown replaces
 * the pending/verified/rejected fields which have no equivalent in this schema):
 * {
 *   "overall": { "total_num_of_questions": 1000 },
 *   "categories": {
 *     "9":  { "total_question_count": 179, "total_easy_question_count": 70, ... },
 *     "10": { ... },
 *     ...
 *   }
 * }
 *
 * The categories map key is the stringified category ID ("9", "10", ...) to
 * mirror the OTB API convention.
 * Only categories that have at least one question appear in the map.
 */
public record GlobalCountResponse(
        OverallCountDto overall,
        Map<String, QuestionCountDto> categories
) {}
