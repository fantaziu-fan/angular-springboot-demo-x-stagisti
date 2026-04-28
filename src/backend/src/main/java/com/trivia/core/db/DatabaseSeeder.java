package com.trivia.core.db;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Seeds the database with categories, questions, and default users on first boot.
 *
 * Uses JdbcTemplate for raw SQL inserts so that this class compiles and runs correctly
 * even before the Category and Question JPA entities exist (they live in feature modules
 * that are built later). This is an intentional architectural choice — see T03 in tasks.md.
 *
 * seed.json is loaded from the classpath (src/main/resources/seed.json).
 * The file is the canonical copy at the project root; it is also committed into resources
 * so it is available both from IDE and from the packaged jar without any filesystem path magic.
 */
@Component
public class DatabaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private static final int BATCH_SIZE = 500;

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(JdbcTemplate jdbc, ObjectMapper objectMapper, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        createTablesIfAbsent();
        seedQuestionsAndCategories();
        seedUsers();
    }

    // --- DDL bootstrap ---

    /**
     * Ensures all application tables exist before any seeding logic runs a COUNT(*).
     * Using CREATE TABLE IF NOT EXISTS is idempotent: when T06/T07 add the corresponding
     * JPA entities, Hibernate will see the tables already present and skip creation.
     * The users table is intentionally omitted — Hibernate creates it via the User entity (T04).
     */
    private void createTablesIfAbsent() {
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS categories (
                    id   INTEGER PRIMARY KEY,
                    name TEXT    NOT NULL
                )""");

        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS questions (
                    id               INTEGER PRIMARY KEY AUTOINCREMENT,
                    category_id      INTEGER NOT NULL REFERENCES categories(id),
                    type             TEXT    NOT NULL CHECK(type IN ('multiple', 'boolean')),
                    difficulty       TEXT    NOT NULL CHECK(difficulty IN ('easy', 'medium', 'hard')),
                    question         TEXT    NOT NULL,
                    correct_answer   TEXT    NOT NULL,
                    incorrect_answers TEXT   NOT NULL
                )""");

        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS tokens (
                    token      TEXT    PRIMARY KEY,
                    served_ids TEXT    NOT NULL DEFAULT '[]',
                    created_at INTEGER NOT NULL,
                    last_used  INTEGER NOT NULL
                )""");

        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS refresh_tokens (
                    token      TEXT    PRIMARY KEY,
                    user_id    INTEGER NOT NULL REFERENCES users(id),
                    expires_at INTEGER NOT NULL,
                    created_at INTEGER NOT NULL
                )""");

        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_questions_category   ON questions(category_id)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_questions_difficulty ON questions(difficulty)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_questions_type       ON questions(type)");

        log.debug("DDL bootstrap complete — all tables verified.");
    }

    // --- Questions & Categories ---

    private void seedQuestionsAndCategories() throws Exception {
        Integer questionCount = jdbc.queryForObject("SELECT COUNT(*) FROM questions", Integer.class);
        if (questionCount != null && questionCount > 0) {
            log.info("Questions table already populated ({} rows) — skipping seed.", questionCount);
            return;
        }

        log.info("Questions table is empty — loading seed.json …");
        List<SeedRecord> records = loadSeedRecords();
        log.info("Loaded {} records from seed.json.", records.size());

        insertCategories(records);
        insertQuestions(records);

        log.info("Seeding complete: {} questions inserted.", records.size());
    }

    private List<SeedRecord> loadSeedRecords() throws Exception {
        ClassPathResource resource = new ClassPathResource("seed.json");
        try (InputStream is = resource.getInputStream()) {
            return objectMapper.readValue(is, new TypeReference<List<SeedRecord>>() {});
        }
    }

    private void insertCategories(List<SeedRecord> records) {
        // Collect unique (id, name) pairs while preserving insertion order.
        Map<Integer, String> categories = new LinkedHashMap<>();
        for (SeedRecord r : records) {
            categories.putIfAbsent(r.category_id(), r.category_name());
        }

        // INSERT OR IGNORE: safe to run even if the table already has some categories.
        String sql = "INSERT OR IGNORE INTO categories (id, name) VALUES (?, ?)";
        List<Object[]> args = categories.entrySet().stream()
                .map(e -> new Object[]{e.getKey(), e.getValue()})
                .toList();

        jdbc.batchUpdate(sql, args);
        log.info("Inserted/verified {} categories.", categories.size());
    }

    private void insertQuestions(List<SeedRecord> records) throws Exception {
        String sql = """
                INSERT INTO questions (category_id, type, difficulty, question, correct_answer, incorrect_answers)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        // Process in batches to avoid building one huge parameter list in memory.
        int inserted = 0;
        for (int i = 0; i < records.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, records.size());
            List<SeedRecord> batch = records.subList(i, end);

            List<Object[]> args = batch.stream()
                    .map(r -> {
                        String incorrectAnswersJson = serializeToJson(r.incorrect_answers());
                        return new Object[]{
                                r.category_id(),
                                r.type(),
                                r.difficulty(),
                                r.question(),
                                r.correct_answer(),
                                incorrectAnswersJson
                        };
                    })
                    .toList();

            jdbc.batchUpdate(sql, args);
            inserted += batch.size();
            log.debug("Inserted questions batch: {} / {}", inserted, records.size());
        }
    }

    // --- Users ---

    private void seedUsers() {
        Integer userCount = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        if (userCount != null && userCount > 0) {
            log.info("Users table already populated ({} rows) — skipping user seed.", userCount);
            return;
        }

        log.info("Users table is empty — inserting default users …");

        long now = Instant.now().getEpochSecond();
        String sql = "INSERT INTO users (email, password, role, created_at) VALUES (?, ?, ?, ?)";

        jdbc.batchUpdate(sql, List.of(
                new Object[]{"viewer@trivia.local", passwordEncoder.encode("viewer123"), "viewer", now},
                new Object[]{"editor@trivia.local", passwordEncoder.encode("editor123"), "editor", now},
                new Object[]{"admin@trivia.local",  passwordEncoder.encode("admin123"),  "admin",  now}
        ));

        log.info("Default users created: viewer@trivia.local, editor@trivia.local, admin@trivia.local");
    }

    // --- Helpers ---

    private String serializeToJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (Exception e) {
            // Should never happen with a plain List<String>.
            throw new IllegalStateException("Failed to serialize incorrect_answers to JSON", e);
        }
    }

    /**
     * Internal record matching the structure of each object in seed.json.
     * Field names use underscores to match JSON keys directly (Jackson default mapping).
     */
    private record SeedRecord(
            int category_id,
            String category_name,
            String type,
            String difficulty,
            String question,
            String correct_answer,
            List<String> incorrect_answers
    ) {}
}
