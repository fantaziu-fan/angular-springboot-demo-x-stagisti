package com.trivia.features.categories;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoints for trivia categories.
 *
 * All three endpoints are listed as permitAll() in SecurityConfig — no JWT required.
 * Paths intentionally have no common prefix: they match the Open Trivia DB URL scheme.
 */
@RestController
public class CategoriesController {

    private final CategoriesService categoriesService;

    public CategoriesController(CategoriesService categoriesService) {
        this.categoriesService = categoriesService;
    }

    /**
     * GET /api_category
     * Returns the full list of trivia categories sorted by ID.
     */
    @GetMapping("/api_category")
    public ResponseEntity<CategoryListResponse> listCategories() {
        return ResponseEntity.ok(categoriesService.listAll());
    }

    /**
     * GET /api_count?category={id}
     * Returns total + per-difficulty question counts for one category.
     * 404 if the category ID does not exist.
     */
    @GetMapping("/api_count")
    public ResponseEntity<CategoryCountResponse> countForCategory(
            @RequestParam("category") Long categoryId) {
        return ResponseEntity.ok(categoriesService.countForCategory(categoryId));
    }

    /**
     * GET /api_count_global
     * Returns an overall total and per-category difficulty breakdown for all
     * categories that contain at least one question.
     */
    @GetMapping("/api_count_global")
    public ResponseEntity<GlobalCountResponse> globalCount() {
        return ResponseEntity.ok(categoriesService.globalCount());
    }
}
