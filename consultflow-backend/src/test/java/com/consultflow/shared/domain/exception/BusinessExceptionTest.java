package com.consultflow.shared.domain.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class BusinessExceptionTest {

    @Test
    void shouldCreateBusinessExceptionWithErrorCodeAndMessage() {
        BusinessException exception = new BusinessRuleViolationException("Invalid input");

        assertThat(exception.getMessage()).isEqualTo("Invalid input");
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION);
        assertThat(exception.getStatus()).isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultStatus());
    }

    @Test
    void shouldCreateEntityNotFoundException() {
        EntityNotFoundException exception = new EntityNotFoundException("User", "123");

        assertThat(exception.getMessage()).isEqualTo("User not found with identifier: 123");
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ENTITY_NOT_FOUND);
        assertThat(exception.getStatus()).isEqualTo(ErrorCode.ENTITY_NOT_FOUND.getDefaultStatus());
    }

    @Test
    void shouldCreateConflictException() {
        ConflictException exception = new ConflictException("Resource already exists");

        assertThat(exception.getMessage()).isEqualTo("Resource already exists");
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
        assertThat(exception.getStatus()).isEqualTo(ErrorCode.CONFLICT.getDefaultStatus());
    }

    @Test
    void shouldCreateUnauthorizedAccessException() {
        UnauthorizedAccessException exception = new UnauthorizedAccessException("Access denied");

        assertThat(exception.getMessage()).isEqualTo("Access denied");
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
        assertThat(exception.getStatus()).isEqualTo(ErrorCode.UNAUTHORIZED.getDefaultStatus());
    }
}