package com.consultflow.shared.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

/**
 * Builder for creating RFC 9457 Problem Detail responses.
 * <p>
 * Provides a fluent API for constructing consistent error responses
 * with all required and optional fields.
 */
public final class ProblemDetailBuilder {

    private final ProblemDetail problemDetail;

    private ProblemDetailBuilder(HttpStatus status) {
        this.problemDetail = ProblemDetail.forStatus(status);
    }

    /**
     * Creates a new builder with the given HTTP status.
     *
     * @param status the HTTP status
     * @return a new builder
     */
    public static ProblemDetailBuilder status(HttpStatus status) {
        return new ProblemDetailBuilder(status);
    }

    /**
     * Creates a new builder with the given HTTP status code.
     *
     * @param statusCode the HTTP status code
     * @return a new builder
     */
    public static ProblemDetailBuilder status(int statusCode) {
        return new ProblemDetailBuilder(HttpStatus.valueOf(statusCode));
    }

    /**
     * Sets the title of the problem.
     *
     * @param title the title
     * @return this builder
     */
    public ProblemDetailBuilder title(String title) {
        problemDetail.setTitle(title);
        return this;
    }

    /**
     * Sets the detail message of the problem.
     *
     * @param detail the detail message
     * @return this builder
     */
    public ProblemDetailBuilder detail(String detail) {
        problemDetail.setDetail(detail);
        return this;
    }

    /**
     * Sets the instance URI of the problem.
     *
     * @param instance the instance URI
     * @return this builder
     */
    public ProblemDetailBuilder instance(URI instance) {
        problemDetail.setInstance(instance);
        return this;
    }

    /**
     * Sets the instance URI from a string.
     *
     * @param instance the instance URI string
     * @return this builder
     */
    public ProblemDetailBuilder instance(String instance) {
        problemDetail.setInstance(URI.create(instance));
        return this;
    }

    /**
     * Sets the error type URI.
     *
     * @param type the type URI
     * @return this builder
     */
    public ProblemDetailBuilder type(String type) {
        problemDetail.setType(URI.create(type));
        return this;
    }

    /**
     * Adds a custom property to the problem detail.
     *
     * @param name  the property name
     * @param value the property value
     * @return this builder
     */
    public ProblemDetailBuilder property(String name, Object value) {
        problemDetail.setProperty(name, value);
        return this;
    }

    /**
     * Adds multiple custom properties.
     *
     * @param properties the properties map
     * @return this builder
     */
    public ProblemDetailBuilder properties(Map<String, Object> properties) {
        properties.forEach(problemDetail::setProperty);
        return this;
    }

    /**
     * Adds the current correlation ID as a property.
     *
     * @return this builder
     */
    public ProblemDetailBuilder correlationId() {
        problemDetail.setProperty("correlationId", com.consultflow.shared.audit.CorrelationIdFilter.getCorrelationId());
        return this;
    }

    /**
     * Adds a timestamp property.
     *
     * @return this builder
     */
    public ProblemDetailBuilder timestamp() {
        problemDetail.setProperty("timestamp", Instant.now().toString());
        return this;
    }

    /**
     * Builds the ProblemDetail.
     *
     * @return the built ProblemDetail
     */
    public ProblemDetail build() {
        return problemDetail;
    }
}