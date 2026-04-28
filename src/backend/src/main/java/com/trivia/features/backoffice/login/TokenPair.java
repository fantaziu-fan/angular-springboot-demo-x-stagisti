package com.trivia.features.backoffice.login;

import com.trivia.core.auth.Role;

/**
 * Internal result of a successful login or token rotation.
 * Carries both raw JWT strings (for cookie setting) and user metadata
 * (for the response body).
 */
public record TokenPair(
        String accessToken,
        String refreshToken,
        String email,
        Role   role
) {
}
