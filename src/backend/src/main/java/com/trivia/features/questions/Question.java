package com.trivia.features.questions;

import com.trivia.features.categories.Category;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * JPA entity for the `questions` table.
 *
 * Notes:
 * - category is @ManyToOne LAZY: use entityManager.find() / getReference() in the service
 *   to avoid N+1 on writes; the lazy proxy is resolved on first access to category.getName().
 * - type and difficulty use custom AttributeConverters to map Java UPPERCASE enums
 *   to lowercase DB values, matching the SQLite CHECK constraints.
 * - incorrectAnswers is stored as a JSON array string ("["A","B","C"]").
 *   Deserialisation to List<String> happens in QuestionsService / response builders.
 */
@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Structural exception: Question carries a schema-level FK on category_id.
    // Dependency on Category is unidirectional (questions → categories, never the reverse).
    // This is an accepted exception to the cross-feature isolation rule — see docs/architecture.md.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Convert(converter = QuestionType.QuestionTypeConverter.class)
    @Column(nullable = false)
    private QuestionType type;

    @Convert(converter = Difficulty.DifficultyConverter.class)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Column(nullable = false)
    private String question;

    @Column(name = "correct_answer", nullable = false)
    private String correctAnswer;

    // Stored as JSON array string: ["A","B","C"] or ["True"] / ["False"]
    @Column(name = "incorrect_answers", columnDefinition = "TEXT", nullable = false)
    private String incorrectAnswers;

    // --- Getters / Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public QuestionType getType() {
        return type;
    }

    public void setType(QuestionType type) {
        this.type = type;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public String getIncorrectAnswers() {
        return incorrectAnswers;
    }

    public void setIncorrectAnswers(String incorrectAnswers) {
        this.incorrectAnswers = incorrectAnswers;
    }
}
