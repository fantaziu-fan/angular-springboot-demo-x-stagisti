package com.trivia.features.backoffice.login;

/** Body returned by /auth/login, /auth/refresh, and /auth/register. */
public record LoginResponse(String email, String role) {
}
