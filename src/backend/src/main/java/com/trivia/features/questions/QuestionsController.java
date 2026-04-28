package com.trivia.features.questions;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Questions controller — all question-related endpoints.
 *
 * Public:
 *   GET /api  — Open Trivia DB compatible, no auth required (permitted in SecurityConfig)
 *
 * Admin (require authentication; role granularity via @PreAuthorize):
 *   GET    /admin/questions       — viewer+
 *   POST   /admin/questions       — editor+
 *   PUT    /admin/questions/{id}  — editor+
 *   DELETE /admin/questions/{id}  — admin
 *   POST   /admin/import          — admin
 */
@RestController
public class QuestionsController {

    private final QuestionsService questionsService;

    public QuestionsController(QuestionsService questionsService) {
        this.questionsService = questionsService;
    }

    // -----------------------------------------------------------------------
    // Public endpoint — GET /api
    // -----------------------------------------------------------------------

    /**
     * Fetch random questions matching the supplied filters.
     * Compatible with the Open Trivia DB API contract.
     *
     * @param amount     number of questions (1-50, default 10)
     * @param category   category ID filter (optional)
     * @param difficulty "easy" / "medium" / "hard" (optional)
     * @param type       "multiple" / "boolean" (optional)
     * @param token      session token for deduplication (optional)
     * @param encode     "base64" to base64-encode all string fields (optional)
     */
    @GetMapping("/api")
    public ApiResponse getPublicQuestions(
            @RequestParam(required = false) Integer amount,
            @RequestParam(required = false) Long category,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String token,
            @RequestParam(required = false) String encode
    ) {
        return questionsService.getPublicQuestions(amount, category, difficulty, type, token, encode);
    }

    // -----------------------------------------------------------------------
    // Admin — GET /admin/questions
    // -----------------------------------------------------------------------

    /**
     * Paginated, filterable list of questions for the backoffice.
     * Type and difficulty params are passed as strings and parsed in the service
     * (avoids needing a custom ConversionService registration for @RequestParam enums).
     *
     * @param category   filter by category ID (optional)
     * @param difficulty filter: "easy" / "medium" / "hard" (optional)
     * @param type       filter: "multiple" / "boolean" (optional)
     * @param q          full-text search on question text (optional)
     * @param pageable   page / size / sort — defaults: size=20, sort=id ASC
     */
    @GetMapping("/admin/questions")
    @PreAuthorize("hasAnyRole('VIEWER', 'EDITOR', 'ADMIN')")
    public Page<QuestionResponse> getAdminQuestions(
            @RequestParam(required = false) Long category,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        return questionsService.getAdminQuestions(category, difficulty, type, q, pageable);
    }

    // -----------------------------------------------------------------------
    // Admin — GET /admin/questions/{id}
    // -----------------------------------------------------------------------

    @GetMapping("/admin/questions/{id}")
    @PreAuthorize("hasAnyRole('VIEWER', 'EDITOR', 'ADMIN')")
    public QuestionResponse getQuestionById(@PathVariable Long id) {
        return questionsService.getById(id);
    }

    // -----------------------------------------------------------------------
    // Admin — POST /admin/questions
    // -----------------------------------------------------------------------

    @PostMapping("/admin/questions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    public QuestionResponse createQuestion(@RequestBody @Valid QuestionRequest request) {
        return questionsService.createQuestion(request);
    }

    // -----------------------------------------------------------------------
    // Admin — PUT /admin/questions/{id}
    // -----------------------------------------------------------------------

    @PutMapping("/admin/questions/{id}")
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    public QuestionResponse updateQuestion(
            @PathVariable Long id,
            @RequestBody @Valid QuestionRequest request
    ) {
        return questionsService.updateQuestion(id, request);
    }

    // -----------------------------------------------------------------------
    // Admin — DELETE /admin/questions/{id}
    // -----------------------------------------------------------------------

    @DeleteMapping("/admin/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteQuestion(@PathVariable Long id) {
        questionsService.deleteQuestion(id);
    }

    // -----------------------------------------------------------------------
    // Admin — POST /admin/import
    // -----------------------------------------------------------------------

    /**
     * Bulk import in Open Trivia DB / seed.json format.
     * Partial success: failed records are counted but do not abort the batch.
     */
    @PostMapping("/admin/import")
    @PreAuthorize("hasRole('ADMIN')")
    public ImportResult importQuestions(@RequestBody List<ImportRecord> records) {
        return questionsService.importQuestions(records);
    }
}
