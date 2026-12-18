package com.consultflow.shared.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing a user identifier.
 * Ensures type safety and prevents accidental mixing with other UUID identifiers.
 */
public record UserId(UUID value) {

    /**
     * Creates a new UserId from a UUID.
     *
     * @param value the UUID value, must not be null
     * @return a new UserId
     * @throws NullPointerException if value is null
     */
    public static UserId of(UUID value) {
        return new UserId(Objects.requireNonNull(value, "UserId value cannot be null"));
    }

    /**
     * Generates a new random UserId.
     *
     * @return a new UserId with a random UUID
     */
    public static UserId generate() {
        return new UserId(UUID.randomUUID());
    }

    /**
     * Creates a UserId from a string representation.
     *
     * @param value the string representation of a UUID
     * @return a new UserId
     * @throws IllegalArgumentException if the string is not a valid UUID
     */
    public static UserId fromString(String value) {
        return new UserId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}