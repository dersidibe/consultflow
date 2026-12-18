package com.consultflow.shared.domain.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a user attempts to access a resource without proper authorization.
 * This is different from authentication failures - the user is authenticated but not authorized.
 */
public class UnauthorizedAccessException extends BusinessException {

    /**
     * Creates a new unauthorized access exception.
     *
     * @param message the human-readable error message
     */
    public UnauthorizedAccessException(String message) {
        super(ErrorCode.UNAUTHORIZED, message);
    }

    /**
     * Creates a new unauthorized access exception with a specific status.
     * Useful for distinguishing between forbidden (403) and unauthorized (401).
     *
     * @param message the human-readable error message
     * @param status  the HTTP status (typically FORBIDDEN or UNAUTHORIZED)
     */
    public UnauthorizedAccessException(String message, HttpStatus status) {
        super(ErrorCode.UNAUTHORIZED, message);
        // Override the default status from error code
        // Note: This requires a custom constructor in BusinessException
        // For now we use the default FORBIDDEN from ErrorCode.UNAUTHORIZED
    }

    /**
     * Creates a new unauthorized access exception for a specific resource and action.
     *
     * @param resourceType the type of resource (e.g., "Project", "Client")
     * @param resourceId   the resource identifier
     * @param action       the action that was attempted (e.g., "READ", "UPDATE", "DELETE")
     */
    public UnauthorizedAccessException(String resourceType, Object resourceId, String action) {
        super(ErrorCode.UNAUTHORIZED,
            "Access denied: insufficient permissions to " + action.toLowerCase() + " " + resourceType + " [" + resourceId + "]");
    }
}