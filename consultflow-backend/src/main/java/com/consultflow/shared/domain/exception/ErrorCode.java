package com.consultflow.shared.domain.exception;

import org.springframework.http.HttpStatus;

/**
 * Standardized error codes for the ConsultFlow application.
 * Each error code maps to a default HTTP status and a human-readable title.
 */
public enum ErrorCode {
    // Generic errors
    INTERNAL_ERROR("Internal Server Error", HttpStatus.INTERNAL_SERVER_ERROR),
    VALIDATION_FAILED("Validation Failed", HttpStatus.BAD_REQUEST),
    BAD_REQUEST("Bad Request", HttpStatus.BAD_REQUEST),

    // Authentication & Authorization
    UNAUTHENTICATED("Unauthenticated", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED("Unauthorized", HttpStatus.FORBIDDEN),
    TOKEN_EXPIRED("Token Expired", HttpStatus.UNAUTHORIZED),
    TOKEN_INVALID("Token Invalid", HttpStatus.UNAUTHORIZED),
    REFRESH_TOKEN_REVOKED("Refresh Token Revoked", HttpStatus.UNAUTHORIZED),
    REFRESH_TOKEN_REUSED("Refresh Token Reuse Detected", HttpStatus.UNAUTHORIZED),
    INSUFFICIENT_PERMISSIONS("Insufficient Permissions", HttpStatus.FORBIDDEN),

    // Resource errors
    ENTITY_NOT_FOUND("Resource Not Found", HttpStatus.NOT_FOUND),
    ENTITY_ALREADY_EXISTS("Resource Already Exists", HttpStatus.CONFLICT),
    CONFLICT("Resource Conflict", HttpStatus.CONFLICT),
    RESOURCE_LOCKED("Resource Locked", HttpStatus.CONFLICT),

    // Business rule violations
    BUSINESS_RULE_VIOLATION("Business Rule Violation", HttpStatus.BAD_REQUEST),
    INVALID_STATE_TRANSITION("Invalid State Transition", HttpStatus.BAD_REQUEST),
    INVALID_OPERATION("Invalid Operation", HttpStatus.BAD_REQUEST),
    QUOTA_EXCEEDED("Quota Exceeded", HttpStatus.TOO_MANY_REQUESTS),

    // Tenant isolation
    TENANT_MISMATCH("Tenant Mismatch", HttpStatus.FORBIDDEN),
    CROSS_TENANT_ACCESS_DENIED("Cross-Tenant Access Denied", HttpStatus.FORBIDDEN),

    // File handling
    FILE_TOO_LARGE("File Too Large", HttpStatus.PAYLOAD_TOO_LARGE),
    INVALID_FILE_TYPE("Invalid File Type", HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    FILE_NOT_FOUND("File Not Found", HttpStatus.NOT_FOUND),
    STORAGE_ERROR("Storage Error", HttpStatus.INTERNAL_SERVER_ERROR),

    // External services
    EXTERNAL_SERVICE_UNAVAILABLE("External Service Unavailable", HttpStatus.SERVICE_UNAVAILABLE),
    EMAIL_SEND_FAILED("Email Send Failed", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String title;
    private final HttpStatus defaultStatus;

    ErrorCode(String title, HttpStatus defaultStatus) {
        this.title = title;
        this.defaultStatus = defaultStatus;
    }

    public String getTitle() {
        return title;
    }

    public HttpStatus getDefaultStatus() {
        return defaultStatus;
    }
}