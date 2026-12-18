package com.consultflow.shared.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing a correlation identifier for request tracing.
 * Used to correlate log entries across service boundaries.
 */
public record CorrelationId(String value) {

    /**
     * Creates a new CorrelationId from a string value.
     *
     * @param value the correlation ID string, must not be null or blank
     * @return a new CorrelationId
     * @throws NullPointerException     if value is null
     * @throws IllegalArgumentException if value is blank
     */
    public static CorrelationId of(String value) {
        Objects.requireNonNull(value, "CorrelationId value cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("CorrelationId value cannot be blank");
        }
        return new CorrelationId(value);
    }

    /**
     * Generates a new random CorrelationId.
     *
     * @return a new CorrelationId with a random UUID
     */
    public static CorrelationId generate() {
        return new CorrelationId(UUID.randomUUID().toString());
    }

    @Override
    public String toString() {
        return value;
    }
}