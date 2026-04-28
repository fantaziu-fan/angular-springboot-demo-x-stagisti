package com.trivia.features.categories;

import com.trivia.core.exceptions.ResourceNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CategoriesService {

    private final CategoriesRepository categoriesRepository;

    public CategoriesService(CategoriesRepository categoriesRepository) {
        this.categoriesRepository = categoriesRepository;
    }

    // --- GET /api_category ---

    public CategoryListResponse listAll() {
        List<CategoryDto> dtos = categoriesRepository
                .findAll(Sort.by("id"))
                .stream()
                .map(CategoryDto::from)
                .toList();
        return new CategoryListResponse(dtos);
    }

    // --- GET /api_count?category={id} ---

    public CategoryCountResponse countForCategory(Long categoryId) {
        if (!categoriesRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category not found: " + categoryId);
        }

        List<Object[]> rows = categoriesRepository.findQuestionCountsByCategoryId(categoryId);
        // COUNT(*) always returns exactly one row, even when no questions match.
        Object[] row = rows.get(0);

        return new CategoryCountResponse(
                categoryId,
                toQuestionCountDto(row, 0)
        );
    }

    // --- GET /api_count_global ---

    public GlobalCountResponse globalCount() {
        List<Object[]> rows = categoriesRepository.findGlobalCounts();

        // LinkedHashMap preserves insertion order (categories are already sorted by category_id).
        Map<String, QuestionCountDto> categoryMap = new LinkedHashMap<>();
        long grandTotal    = 0L;
        long grandEasy     = 0L;
        long grandMedium   = 0L;
        long grandHard     = 0L;
        long grandMultiple = 0L;
        long grandBoolean  = 0L;

        for (Object[] row : rows) {
            // row layout: [category_id(0), total(1), easy(2), medium(3), hard(4), multiple(5), boolean(6)]
            String categoryId = String.valueOf(((Number) row[0]).longValue());
            QuestionCountDto counts = toQuestionCountDto(row, 1);
            categoryMap.put(categoryId, counts);
            grandTotal    += counts.totalQuestionCount();
            grandEasy     += counts.totalEasyQuestionCount();
            grandMedium   += counts.totalMediumQuestionCount();
            grandHard     += counts.totalHardQuestionCount();
            grandMultiple += toLong(row[5]);
            grandBoolean  += toLong(row[6]);
        }

        return new GlobalCountResponse(
                new OverallCountDto(grandTotal, grandEasy, grandMedium, grandHard, grandMultiple, grandBoolean),
                categoryMap
        );
    }

    // --- Helpers ---

    /**
     * Converts a native-query result row into a QuestionCountDto.
     *
     * @param row    the Object[] row from the native query
     * @param offset column index of the first count value (0 for single-category
     *               query; 1 for global query where column 0 is category_id)
     */
    private QuestionCountDto toQuestionCountDto(Object[] row, int offset) {
        long total  = toLong(row[offset]);
        long easy   = toLong(row[offset + 1]);
        long medium = toLong(row[offset + 2]);
        long hard   = toLong(row[offset + 3]);
        return new QuestionCountDto(total, easy, medium, hard);
    }

    /**
     * Safe cast from the SQLite/Hibernate native-query integer result.
     * SQLite returns INTEGER values as Integer or Long depending on the value
     * magnitude; using Number as the intermediate type handles both.
     */
    private long toLong(Object value) {
        if (value == null) return 0L;
        return ((Number) value).longValue();
    }
}
