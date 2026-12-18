package com.consultflow.shared.domain.exception;

import org.springframework.http.HttpStatus;

/**
 * Base exception for all business-level exceptions in ConsultFlow.
 * Carries an error code and HTTP status for proper API error responses.
 */
public abstract class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus status;

    /**
     * Creates a new business exception with the given error code and message.
     *
     * @param errorCode the error code classifying this exception
     * @param message   the human-readable error message
     */
    protected BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.status = errorCode.getDefaultStatus();
    }

    /**
     * Creates a new business exception with the given error code, message, and cause.
     *
     * @param errorCode the error code classifying this exception
     * @param message   the human-readable error message
     * @param cause     the underlying cause
     */
    protected BusinessException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.status = errorCode.getDefaultStatus();
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }
}