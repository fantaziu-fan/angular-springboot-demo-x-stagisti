package com.trivia.core.exceptions;

/**
 * Standard error envelope returned by GlobalExceptionHandler for all error responses.
 * Shape: { "status": 400, "error": "Bad Request", "message": "..." }
 */
public record ErrorResponse(int status, String error, String message) {
}
