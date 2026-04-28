package com.trivia.features.users;

/**
 * Response DTO for user data — password field intentionally omitted.
 */
public record UserResponse(Long id, String email, String role, Long createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole().name().toLowerCase(),
                user.getCreatedAt()
        );
    }
}
