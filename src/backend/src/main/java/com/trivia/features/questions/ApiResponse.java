package com.trivia.features.questions;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Top-level wrapper for GET /api — mirrors the Open Trivia DB response envelope.
 *
 * Response codes:
 *   0 — Success
 *   1 — No Results (no questions matching the filters)
 *   2 — Invalid Parameter
 *   3 — Token Not Found
 *   4 — Token Empty (all matching questions already served)
 */
public record ApiResponse(
        @JsonProperty("response_code") int responseCode,
        List<PublicQuestionResponse> results
) {}
