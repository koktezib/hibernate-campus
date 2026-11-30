package ru.campus.service;

public class DomainError extends RuntimeException {
    public enum Kind { MISSING, CONFLICT, INVALID, FORBIDDEN }
    private final Kind kind;

    public DomainError(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() { return kind; }
}
