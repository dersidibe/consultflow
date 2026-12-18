package com.consultflow.shared.domain.exception;

/**
 * Exception thrown when a requested entity is not found.
 * This is typically used when a repository lookup returns empty.
 */
public class EntityNotFoundException extends BusinessException {

    /**
     * Creates a new entity not found exception.
     *
     * @param entityName the name of the entity type (e.g., "Project", "Client")
     * @param identifier the identifier that was not found
     */
    public EntityNotFoundException(String entityName, Object identifier) {
        super(ErrorCode.ENTITY_NOT_FOUND, entityName + " not found with identifier: " + identifier);
    }

    /**
     * Creates a new entity not found exception with a custom message.
     *
     * @param message the human-readable error message
     */
    public EntityNotFoundException(String message) {
        super(ErrorCode.ENTITY_NOT_FOUND, message);
    }
}