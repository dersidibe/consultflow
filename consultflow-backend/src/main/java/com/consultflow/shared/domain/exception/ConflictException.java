package com.consultflow.shared.domain.exception;

/**
 * Exception thrown when a resource conflict occurs.
 * This typically happens when trying to create a resource that already exists
 * or when an optimistic locking conflict is detected.
 */
public class ConflictException extends BusinessException {

    /**
     * Creates a new conflict exception.
     *
     * @param message the human-readable error message
     */
    public ConflictException(String message) {
        super(ErrorCode.CONFLICT, message);
    }

    /**
     * Creates a new conflict exception with a cause.
     *
     * @param message the human-readable error message
     * @param cause   the underlying cause
     */
    public ConflictException(String message, Throwable cause) {
        super(ErrorCode.CONFLICT, message, cause);
    }
}