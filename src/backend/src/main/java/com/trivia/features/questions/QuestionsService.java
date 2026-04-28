package com.trivia.features.questions;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trivia.core.exceptions.BadRequestException;
import com.trivia.core.exceptions.ResourceNotFoundException;
import com.trivia.features.categories.Category;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class QuestionsService {

    private static final Logger log = LoggerFactory.getLogger(QuestionsService.class);

    // Open Trivia DB response codes
    public static final int RC_SUCCESS         = 0;
    public static final int RC_NO_RESULTS      = 1;
    public static final int RC_INVALID_PARAM   = 2;
    public static final int RC_TOKEN_NOT_FOUND = 3;
    public static final int RC_TOKEN_EMPTY     = 4;

    private static final int DEFAULT_AMOUNT = 10;
    private static final int MAX_AMOUNT     = 50;

    private final QuestionsRepository questionsRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @PersistenceContext
    private EntityManager entityManager;

    public QuestionsService(QuestionsRepository questionsRepository,
                            JdbcTemplate jdbcTemplate,
                            ObjectMapper objectMapper) {
        this.questionsRepository = questionsRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    // ==========================================================================
    // Public API — GET /api
    // ==========================================================================

    /**
     * Fetches random questions matching the given filters, optionally using a session
     * token to avoid returning already-seen questions.
     *
     * @param amount      how many questions (1-50, default 10)
     * @param categoryId  filter by category; null = any
     * @param diffStr     filter by difficulty ("easy"/"medium"/"hard"); null/blank = any
     * @param typeStr     filter by type ("multiple"/"boolean"); null/blank = any
     * @param tokenStr    session token for deduplication; null/blank = no token
     * @param encode      "base64" to base64-encode all string fields; otherwise plain
     */
    public ApiResponse getPublicQuestions(Integer amount,
                                          Long categoryId,
                                          String diffStr,
                                          String typeStr,
                                          String tokenStr,
                                          String encode) {
        // --- Validate amount ---
        if (amount == null) amount = DEFAULT_AMOUNT;
        if (amount < 1 || amount > MAX_AMOUNT) {
            return new ApiResponse(RC_INVALID_PARAM, Collections.emptyList());
        }

        // --- Parse and validate difficulty / type (null = not filtered; invalid = RC_INVALID_PARAM) ---
        String difficulty;
        String type;
        try {
            difficulty = parseDifficultyParam(diffStr);
            type       = parseTypeParam(typeStr);
        } catch (IllegalArgumentException e) {
            return new ApiResponse(RC_INVALID_PARAM, Collections.emptyList());
        }

        // --- Fetch questions (with or without token) ---
        List<Question> questions;

        if (tokenStr != null && !tokenStr.isBlank()) {
            ApiResponse tokenResult = handleTokenFetch(tokenStr, categoryId, difficulty, type, amount, encode);
            if (tokenResult != null) return tokenResult; // early-exit for error codes
            // If null: handleTokenFetch cannot return null — always returns or populates
            // (this path is unreachable, but compiler needs a value)
            return new ApiResponse(RC_NO_RESULTS, Collections.emptyList());
        } else {
            questions = questionsRepository.findRandom(categoryId, difficulty, type, amount);
        }

        if (questions.isEmpty()) {
            return new ApiResponse(RC_NO_RESULTS, Collections.emptyList());
        }

        return new ApiResponse(RC_SUCCESS, toPublicResponses(questions, encode));
    }

    /**
     * Handles the token-based question fetch path.
     * Always returns a non-null ApiResponse.
     */
    private ApiResponse handleTokenFetch(String tokenStr,
                                         Long categoryId,
                                         String difficulty,
                                         String type,
                                         int amount,
                                         String encode) {
        // Look up the token
        Map<String, Object> tokenRow = lookupToken(tokenStr);
        if (tokenRow == null) {
            return new ApiResponse(RC_TOKEN_NOT_FOUND, Collections.emptyList());
        }

        List<Long> servedIds = deserializeServedIds((String) tokenRow.get("served_ids"));

        // Total questions matching the filters (ignoring servedIds)
        long totalMatching = questionsRepository.countFiltered(categoryId, difficulty, type);
        if (totalMatching == 0) {
            return new ApiResponse(RC_NO_RESULTS, Collections.emptyList());
        }

        // If all matching questions have been served already → token empty
        if (servedIds.size() >= totalMatching) {
            return new ApiResponse(RC_TOKEN_EMPTY, Collections.emptyList());
        }

        List<Question> questions;
        if (servedIds.isEmpty()) {
            questions = questionsRepository.findRandom(categoryId, difficulty, type, amount);
        } else {
            questions = questionsRepository.findRandomExcluding(categoryId, difficulty, type, amount, servedIds);
        }

        if (questions.isEmpty()) {
            // Edge case: served count < total but no results (e.g. exactly at boundary)
            return new ApiResponse(RC_TOKEN_EMPTY, Collections.emptyList());
        }

        // Update token: append newly served IDs
        List<Long> updatedServedIds = new ArrayList<>(servedIds);
        questions.forEach(q -> updatedServedIds.add(q.getId()));
        updateToken(tokenStr, updatedServedIds);

        return new ApiResponse(RC_SUCCESS, toPublicResponses(questions, encode));
    }

    // ==========================================================================
    // Admin API — GET /admin/questions (paginated, filterable)
    // ==========================================================================

    public Page<QuestionResponse> getAdminQuestions(Long categoryId,
                                                     String diffStr,
                                                     String typeStr,
                                                     String search,
                                                     Pageable pageable) {
        Difficulty difficulty;
        QuestionType type;
        try {
            difficulty = (diffStr != null && !diffStr.isBlank()) ? Difficulty.fromValue(diffStr) : null;
            type       = (typeStr != null && !typeStr.isBlank()) ? QuestionType.fromValue(typeStr) : null;
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }

        Specification<Question> spec = buildSpec(categoryId, difficulty, type, search);
        return questionsRepository.findAll(spec, pageable).map(this::toAdminResponse);
    }

    // ==========================================================================
    // Admin API — GET /admin/questions/{id}
    // ==========================================================================

    public QuestionResponse getById(Long id) {
        Question q = questionsRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + id));
        return toAdminResponse(q);
    }

    // ==========================================================================
    // Admin API — POST /admin/questions
    // ==========================================================================

    @Transactional
    public QuestionResponse createQuestion(QuestionRequest request) {
        Category category = resolveCategory(request.categoryId());

        Question q = new Question();
        q.setCategory(category);
        q.setType(request.type());
        q.setDifficulty(request.difficulty());
        q.setQuestion(request.question());
        q.setCorrectAnswer(request.correctAnswer());
        q.setIncorrectAnswers(serializeList(request.incorrectAnswers()));

        return toAdminResponse(questionsRepository.save(q));
    }

    // ==========================================================================
    // Admin API — PUT /admin/questions/{id}
    // ==========================================================================

    @Transactional
    public QuestionResponse updateQuestion(Long id, QuestionRequest request) {
        Question q = questionsRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + id));

        Category category = resolveCategory(request.categoryId());

        q.setCategory(category);
        q.setType(request.type());
        q.setDifficulty(request.difficulty());
        q.setQuestion(request.question());
        q.setCorrectAnswer(request.correctAnswer());
        q.setIncorrectAnswers(serializeList(request.incorrectAnswers()));

        return toAdminResponse(questionsRepository.save(q));
    }

    // ==========================================================================
    // Admin API — DELETE /admin/questions/{id}
    // ==========================================================================

    @Transactional
    public void deleteQuestion(Long id) {
        if (!questionsRepository.existsById(id)) {
            throw new ResourceNotFoundException("Question not found: " + id);
        }
        questionsRepository.deleteById(id);
    }

    // ==========================================================================
    // Admin API — POST /admin/import (bulk, partial success)
    // ==========================================================================

    /**
     * Imports a list of questions in Open Trivia DB / seed.json format.
     * Each record is inserted independently via JdbcTemplate so that a failure
     * on one row does not roll back the entire batch — partial success is allowed.
     */
    public ImportResult importQuestions(List<ImportRecord> records) {
        int imported = 0;
        int skipped  = 0;
        List<String> errors = new ArrayList<>();

        for (ImportRecord record : records) {
            try {
                // Validate enum values before inserting
                QuestionType.fromValue(record.type());
                Difficulty.fromValue(record.difficulty());

                jdbcTemplate.update(
                        "INSERT INTO questions (category_id, type, difficulty, question, correct_answer, incorrect_answers)"
                        + " VALUES (?, ?, ?, ?, ?, ?)",
                        record.categoryId(),
                        record.type().toLowerCase(),
                        record.difficulty().toLowerCase(),
                        record.question(),
                        record.correctAnswer(),
                        serializeList(record.incorrectAnswers())
                );
                imported++;

            } catch (IllegalArgumentException e) {
                skipped++;
                errors.add("Validation error for question '" + truncate(record.question(), 60)
                           + "': " + e.getMessage());
            } catch (Exception e) {
                skipped++;
                errors.add("Insert failed for question '" + truncate(record.question(), 60)
                           + "': " + e.getMessage());
                log.warn("Import failed for record: {}", record.question(), e);
            }
        }

        log.info("Import complete: {} imported, {} skipped.", imported, skipped);
        return new ImportResult(imported, skipped, errors);
    }

    // ==========================================================================
    // Helpers — query spec (admin)
    // ==========================================================================

    private Specification<Question> buildSpec(Long categoryId,
                                               Difficulty difficulty,
                                               QuestionType type,
                                               String search) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (difficulty != null) {
                predicates.add(cb.equal(root.get("difficulty"), difficulty));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(root.get("question"), "%" + search + "%"));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    // ==========================================================================
    // Helpers — response builders
    // ==========================================================================

    private List<PublicQuestionResponse> toPublicResponses(List<Question> questions, String encode) {
        return questions.stream()
                .map(q -> toPublicResponse(q, encode))
                .toList();
    }

    private PublicQuestionResponse toPublicResponse(Question q, String encode) {
        String category      = q.getCategory().getName();
        String type          = q.getType().getValue();
        String difficulty    = q.getDifficulty().getValue();
        String question      = q.getQuestion();
        String correctAnswer = q.getCorrectAnswer();
        List<String> incorrectAnswers = deserializeList(q.getIncorrectAnswers());

        if ("base64".equalsIgnoreCase(encode)) {
            category      = b64(category);
            type          = b64(type);
            difficulty    = b64(difficulty);
            question      = b64(question);
            correctAnswer = b64(correctAnswer);
            incorrectAnswers = incorrectAnswers.stream().map(this::b64).toList();
        }

        return new PublicQuestionResponse(category, type, difficulty, question, correctAnswer, incorrectAnswers);
    }

    private QuestionResponse toAdminResponse(Question q) {
        return new QuestionResponse(
                q.getId(),
                new QuestionResponse.CategoryInfo(q.getCategory().getId(), q.getCategory().getName()),
                q.getType(),
                q.getDifficulty(),
                q.getQuestion(),
                q.getCorrectAnswer(),
                deserializeList(q.getIncorrectAnswers())
        );
    }

    // ==========================================================================
    // Helpers — Category resolution
    // ==========================================================================

    /**
     * Fetches the Category from DB, throwing BadRequestException if it does not exist.
     * Uses EntityManager.find() (single SELECT) to validate existence without
     * depending on CategoriesRepository (which lives in a sibling feature, T06).
     */
    private Category resolveCategory(Long categoryId) {
        Category category = entityManager.find(Category.class, categoryId);
        if (category == null) {
            throw new BadRequestException("Category not found: " + categoryId);
        }
        return category;
    }

    // ==========================================================================
    // Helpers — param parsing
    // ==========================================================================

    /** Returns lowercase difficulty string or null (not filtered). Throws on invalid value. */
    private String parseDifficultyParam(String s) {
        if (s == null || s.isBlank()) return null;
        Difficulty.fromValue(s); // validates; throws IllegalArgumentException if bad
        return s.toLowerCase();
    }

    /** Returns lowercase type string or null (not filtered). Throws on invalid value. */
    private String parseTypeParam(String s) {
        if (s == null || s.isBlank()) return null;
        QuestionType.fromValue(s); // validates; throws IllegalArgumentException if bad
        return s.toLowerCase();
    }

    // ==========================================================================
    // Helpers — token operations (JdbcTemplate — no dependency on features/tokens)
    // ==========================================================================

    private Map<String, Object> lookupToken(String token) {
        try {
            return jdbcTemplate.queryForMap(
                    "SELECT token, served_ids, created_at, last_used FROM tokens WHERE token = ?",
                    token
            );
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private void updateToken(String token, List<Long> servedIds) {
        jdbcTemplate.update(
                "UPDATE tokens SET served_ids = ?, last_used = ? WHERE token = ?",
                serializeList(servedIds),
                Instant.now().getEpochSecond(),
                token
        );
    }

    // ==========================================================================
    // Helpers — JSON serialisation / deserialisation
    // ==========================================================================

    private <T> String serializeList(List<T> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize list to JSON", e);
        }
    }

    private List<String> deserializeList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("Failed to deserialize incorrectAnswers JSON: {}", json);
            return Collections.emptyList();
        }
    }

    private List<Long> deserializeServedIds(String json) {
        if (json == null || json.equals("[]") || json.isBlank()) return new ArrayList<>();
        try {
            return new ArrayList<>(objectMapper.readValue(json, new TypeReference<List<Long>>() {}));
        } catch (Exception e) {
            log.warn("Failed to deserialize served_ids JSON: {}", json);
            return new ArrayList<>();
        }
    }

    // ==========================================================================
    // Helpers — encoding + misc
    // ==========================================================================

    private String b64(String s) {
        if (s == null) return null;
        return Base64.getEncoder().encodeToString(s.getBytes());
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "(null)";
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "…";
    }
}
