package com.consultflow.shared.exception;

import com.consultflow.shared.audit.CorrelationIdFilter;
import com.consultflow.shared.domain.exception.BusinessRuleViolationException;
import com.consultflow.shared.domain.exception.ConflictException;
import com.consultflow.shared.domain.exception.EntityNotFoundException;
import com.consultflow.shared.domain.exception.UnauthorizedAccessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private WebRequest webRequest;
    private HttpServletRequest httpServletRequest;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        httpServletRequest = mock(HttpServletRequest.class);
        when(httpServletRequest.getRequestURI()).thenReturn("/api/v1/test");
        webRequest = new ServletWebRequest(httpServletRequest);
    }

    @Test
    void shouldHandleBusinessRuleViolationException() {
        try (MockedStatic<CorrelationIdFilter> mocked = mockStatic(CorrelationIdFilter.class)) {
            mocked.when(CorrelationIdFilter::getCorrelationId).thenReturn("test-correlation-id");

            BusinessRuleViolationException exception = new BusinessRuleViolationException("Invalid business rule");

            ResponseEntity<ProblemDetail> response = handler.handleBusinessException(exception, webRequest);

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTitle()).isEqualTo("Business Rule Violation");
            assertThat(response.getBody().getDetail()).isEqualTo("Invalid business rule");
            Map<String, Object> properties = response.getBody().getProperties();
            assertThat(properties.get("errorCode")).isEqualTo("BUSINESS_RULE_VIOLATION");
            assertThat(properties.get("correlationId")).isEqualTo("test-correlation-id");
            assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        }
    }

    @Test
    void shouldHandleEntityNotFoundException() {
        try (MockedStatic<CorrelationIdFilter> mocked = mockStatic(CorrelationIdFilter.class)) {
            mocked.when(CorrelationIdFilter::getCorrelationId).thenReturn("test-correlation-id");

            EntityNotFoundException exception = new EntityNotFoundException("User", "123");

            ResponseEntity<ProblemDetail> response = handler.handleEntityNotFound(exception, webRequest);

            assertThat(response.getStatusCode().value()).isEqualTo(404);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTitle()).isEqualTo("Resource Not Found");
            assertThat(response.getBody().getDetail()).isEqualTo("User not found with identifier: 123");
            Map<String, Object> properties = response.getBody().getProperties();
            assertThat(properties.get("errorCode")).isEqualTo("ENTITY_NOT_FOUND");
        }
    }

    @Test
    void shouldHandleConflictException() {
        try (MockedStatic<CorrelationIdFilter> mocked = mockStatic(CorrelationIdFilter.class)) {
            mocked.when(CorrelationIdFilter::getCorrelationId).thenReturn("test-correlation-id");

            ConflictException exception = new ConflictException("Resource already exists");

            ResponseEntity<ProblemDetail> response = handler.handleBusinessException(exception, webRequest);

            assertThat(response.getStatusCode().value()).isEqualTo(409);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTitle()).isEqualTo("Resource Conflict");
            Map<String, Object> properties = response.getBody().getProperties();
            assertThat(properties.get("errorCode")).isEqualTo("CONFLICT");
        }
    }

    @Test
    void shouldHandleUnauthorizedAccessException() {
        try (MockedStatic<CorrelationIdFilter> mocked = mockStatic(CorrelationIdFilter.class)) {
            mocked.when(CorrelationIdFilter::getCorrelationId).thenReturn("test-correlation-id");

            UnauthorizedAccessException exception = new UnauthorizedAccessException("Access denied");

            ResponseEntity<ProblemDetail> response = handler.handleBusinessException(exception, webRequest);

            assertThat(response.getStatusCode().value()).isEqualTo(403);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTitle()).isEqualTo("Unauthorized");
            Map<String, Object> properties = response.getBody().getProperties();
            assertThat(properties.get("errorCode")).isEqualTo("UNAUTHORIZED");
        }
    }

    @Test
    void shouldHandleMethodArgumentNotValidException() {
        try (MockedStatic<CorrelationIdFilter> mocked = mockStatic(CorrelationIdFilter.class)) {
            mocked.when(CorrelationIdFilter::getCorrelationId).thenReturn("test-correlation-id");

            BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "test");
            bindingResult.addError(new FieldError("test", "email", "must be a valid email"));
            bindingResult.addError(new FieldError("test", "password", "must be at least 8 characters"));

            Method method = mock(Method.class);
            MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                null, bindingResult);

            ResponseEntity<ProblemDetail> response = handler.handleValidationErrors(exception, webRequest);

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTitle()).isEqualTo("Validation Failed");
            Map<String, Object> properties = response.getBody().getProperties();
            assertThat(properties.get("errorCode")).isEqualTo("VALIDATION_FAILED");
            assertThat(properties.get("errors")).isInstanceOf(Map.class);
        }
    }

    @Test
    void shouldHandleConstraintViolationException() {
        try (MockedStatic<CorrelationIdFilter> mocked = mockStatic(CorrelationIdFilter.class)) {
            mocked.when(CorrelationIdFilter::getCorrelationId).thenReturn("test-correlation-id");

            ConstraintViolation<?> violation1 = mock(ConstraintViolation.class);
            jakarta.validation.Path path1 = mock(jakarta.validation.Path.class);
            when(violation1.getPropertyPath()).thenReturn(path1);
            when(path1.toString()).thenReturn("email");
            when(violation1.getMessage()).thenReturn("must be a valid email");

            ConstraintViolation<?> violation2 = mock(ConstraintViolation.class);
            jakarta.validation.Path path2 = mock(jakarta.validation.Path.class);
            when(violation2.getPropertyPath()).thenReturn(path2);
            when(path2.toString()).thenReturn("password");
            when(violation2.getMessage()).thenReturn("must be at least 8 characters");

            ConstraintViolationException exception = new ConstraintViolationException(
                Set.of(violation1, violation2));

            ResponseEntity<ProblemDetail> response = handler.handleConstraintViolation(exception, webRequest);

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTitle()).isEqualTo("Validation Failed");
            Map<String, Object> properties = response.getBody().getProperties();
            assertThat(properties.get("errorCode")).isEqualTo("VALIDATION_FAILED");
        }
    }

    @Test
    void shouldHandleUnexpectedException() {
        try (MockedStatic<CorrelationIdFilter> mocked = mockStatic(CorrelationIdFilter.class)) {
            mocked.when(CorrelationIdFilter::getCorrelationId).thenReturn("test-correlation-id");

            Exception exception = new RuntimeException("Unexpected error");

            ResponseEntity<ProblemDetail> response = handler.handleUnexpected(exception, webRequest);

            assertThat(response.getStatusCode().value()).isEqualTo(500);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTitle()).isEqualTo("Internal Server Error");
            assertThat(response.getBody().getDetail()).isEqualTo("An unexpected error occurred");
            Map<String, Object> properties = response.getBody().getProperties();
            assertThat(properties.get("errorCode")).isEqualTo("INTERNAL_ERROR");
        }
    }
}