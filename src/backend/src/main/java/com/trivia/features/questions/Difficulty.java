package com.trivia.features.questions;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Difficulty levels for questions.
 * DB stores lowercase ("easy", "medium", "hard") to match the SQLite CHECK constraint.
 * Jackson serialises/deserialises as lowercase strings (e.g. "easy" in JSON).
 */
public enum Difficulty {

    EASY,
    MEDIUM,
    HARD;

    // --- Jackson (JSON) ---

    @JsonValue
    public String getValue() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static Difficulty fromValue(String value) {
        if (value == null) return null;
        try {
            return Difficulty.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid difficulty: '" + value + "'. Allowed: easy, medium, hard");
        }
    }

    // --- JPA AttributeConverter ---

    @Converter(autoApply = false)
    public static class DifficultyConverter implements AttributeConverter<Difficulty, String> {

        @Override
        public String convertToDatabaseColumn(Difficulty attribute) {
            if (attribute == null) return null;
            return attribute.name().toLowerCase();
        }

        @Override
        public Difficulty convertToEntityAttribute(String dbData) {
            if (dbData == null) return null;
            return Difficulty.valueOf(dbData.toUpperCase());
        }
    }
}
