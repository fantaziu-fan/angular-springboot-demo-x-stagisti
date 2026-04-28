package com.trivia.core.auth;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum Role {

    VIEWER,
    EDITOR,
    ADMIN;

    // Inner converter keeps the mapping next to the enum it belongs to.
    // Persists as lowercase ("viewer", "editor", "admin") to match the SQLite CHECK constraint.
    @Converter(autoApply = true)
    public static class RoleConverter implements AttributeConverter<Role, String> {

        @Override
        public String convertToDatabaseColumn(Role role) {
            if (role == null) return null;
            return role.name().toLowerCase();
        }

        @Override
        public Role convertToEntityAttribute(String dbValue) {
            if (dbValue == null) return null;
            return Role.valueOf(dbValue.toUpperCase());
        }
    }
}
