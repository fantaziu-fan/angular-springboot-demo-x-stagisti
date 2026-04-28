package com.trivia.features.categories;

/**
 * Lightweight projection of a Category — id and name only.
 * Used inside CategoryListResponse for GET /api_category.
 */
public record CategoryDto(Long id, String name) {

    public static CategoryDto from(Category category) {
        return new CategoryDto(category.getId(), category.getName());
    }
}
