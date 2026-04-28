package com.trivia.features.tokens;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response DTO for {@code GET /api_token} — mirrors the Open Trivia DB contract.
 *
 * <ul>
 *   <li>{@code command=request} → {@code response_message} is present</li>
 *   <li>{@code command=reset}   → {@code response_message} is absent (null excluded by @JsonInclude)</li>
 * </ul>
 *
 * Example — request:
 * <pre>{"response_code":0,"response_message":"Token Generated Successfully!","token":"<uuid>"}</pre>
 * Example — reset:
 * <pre>{"response_code":0,"token":"<uuid>"}</pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TokenResponse(
        @JsonProperty("response_code")    int    responseCode,
        @JsonProperty("response_message") String responseMessage,
        String token
) {

    /** Factory for {@code command=request}. */
    static TokenResponse requested(String token) {
        return new TokenResponse(0, "Token Generated Successfully!", token);
    }

    /** Factory for {@code command=reset}. */
    static TokenResponse reset(String token) {
        return new TokenResponse(0, null, token);
    }
}
