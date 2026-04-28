package com.trivia.features.questions;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Question type: multiple-choice or boolean (true/false).
 * DB stores lowercase ("multiple", "boolean") to match the SQLite CHECK constraint.
 * Jackson serialises/deserialises as lowercase strings (e.g. "multiple" in JSON).
 */
public enum QuestionType {

    MULTIPLE,
    BOOLEAN;

    // --- Jackson (JSON) ---

    @JsonValue
    public String getValue() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static QuestionType fromValue(String value) {
        if (value == null) return null;
        try {
            return QuestionType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid type: '" + value + "'. Allowed: multiple, boolean");
        }
    }

    // --- JPA AttributeConverter ---

    @Converter(autoApply = false)
    public static class QuestionTypeConverter implements AttributeConverter<QuestionType, String> {

        @Override
        public String convertToDatabaseColumn(QuestionType attribute) {
            if (attribute == null) return null;
            return attribute.name().toLowerCase();
        }

        @Override
        public QuestionType convertToEntityAttribute(String dbData) {
            if (dbData == null) return null;
            return QuestionType.valueOf(dbData.toUpperCase());
        }
    }
}
