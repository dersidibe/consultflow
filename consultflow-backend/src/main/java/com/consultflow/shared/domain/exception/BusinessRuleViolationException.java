package com.consultflow.shared.domain.exception;

/**
 * Exception thrown when a business rule or invariant is violated.
 * This indicates that the requested operation would violate a domain constraint.
 */
public class BusinessRuleViolationException extends BusinessException {

    /**
     * Creates a new business rule violation exception.
     *
     * @param message the human-readable error message describing the violated rule
     */
    public BusinessRuleViolationException(String message) {
        super(ErrorCode.BUSINESS_RULE_VIOLATION, message);
    }

    /**
     * Creates a new business rule violation exception with a cause.
     *
     * @param message the human-readable error message
     * @param cause   the underlying cause
     */
    public BusinessRuleViolationException(String message, Throwable cause) {
        super(ErrorCode.BUSINESS_RULE_VIOLATION, message, cause);
    }
}