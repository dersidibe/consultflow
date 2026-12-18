package com.consultflow.shared.exception;

import com.consultflow.shared.audit.CorrelationIdFilter;
import com.consultflow.shared.domain.exception.BusinessException;
import com.consultflow.shared.domain.exception.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Global exception handler that converts exceptions to RFC 9457 Problem Details.
 * <p>
 * Ensures consistent error response format across all endpoints and prevents
 * leakage of internal implementation details to clients.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles business exceptions (validation, not found, conflict, unauthorized).
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusinessException(BusinessException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(ex.getStatus());
        problem.setTitle(ex.getErrorCode().getTitle());
        problem.setDetail(ex.getMessage());
        problem.setInstance(URI.create(getPath(request)));
        problem.setProperty("errorCode", ex.getErrorCode().name());
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());

        log.warn("Business exception: {} - {}", ex.getErrorCode(), ex.getMessage());
        return ResponseEntity.status(ex.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }

    /**
     * Handles entity not found exceptions with 404 status.
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleEntityNotFound(EntityNotFoundException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Resource Not Found");
        problem.setDetail(ex.getMessage());
        problem.setInstance(URI.create(getPath(request)));
        problem.setProperty("errorCode", "ENTITY_NOT_FOUND");
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());

        log.debug("Entity not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }

    /**
     * Handles bean validation errors on request bodies.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidationErrors(MethodArgumentNotValidException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Validation Failed");
        problem.setDetail("One or more fields are invalid");
        problem.setInstance(URI.create(getPath(request)));
        problem.setProperty("errorCode", "VALIDATION_FAILED");
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());

        Map<String, java.util.List<String>> errors = ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.groupingBy(
                FieldError::getField,
                Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())
            ));
        problem.setProperty("errors", errors);

        log.debug("Validation failed: {}", errors);
        return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }

    /**
     * Handles constraint violations on path variables and request parameters.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Validation Failed");
        problem.setDetail("One or more parameters are invalid");
        problem.setInstance(URI.create(getPath(request)));
        problem.setProperty("errorCode", "VALIDATION_FAILED");
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());

        Map<String, java.util.List<String>> errors = ex.getConstraintViolations().stream()
            .collect(Collectors.groupingBy(
                v -> v.getPropertyPath().toString(),
                Collectors.mapping(jakarta.validation.ConstraintViolation::getMessage, Collectors.toList())
            ));
        problem.setProperty("errors", errors);

        return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }

    /**
     * Handles all other unexpected exceptions.
     * Logs the full stack trace server-side but returns a generic error to the client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, WebRequest request) {
        log.error("Unexpected error", ex);

        var problem = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        problem.setTitle("Internal Server Error");
        problem.setDetail("An unexpected error occurred");
        problem.setInstance(URI.create(getPath(request)));
        problem.setProperty("errorCode", "INTERNAL_ERROR");
        problem.setProperty("correlationId", CorrelationIdFilter.getCorrelationId());

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(problem);
    }

    private String getPath(WebRequest request) {
        String description = request.getDescription(false);
        return description.replace("uri=", "");
    }
}