package ru.artwell.backend.user.model;

public enum UserRole {
    CONTRACTOR,
    CUSTOMER;

    public static UserRole fromHeader(String value) {
        if (value == null || value.isBlank()) {
            return CONTRACTOR;
        }
        return UserRole.valueOf(value.trim().toUpperCase());
    }
}
