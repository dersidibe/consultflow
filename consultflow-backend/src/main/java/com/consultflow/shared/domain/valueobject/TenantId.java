package com.consultflow.shared.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing a tenant (organization) identifier.
 * Ensures type safety and prevents accidental mixing with other UUID identifiers.
 */
public record TenantId(UUID value) {

    /**
     * Creates a new TenantId from a UUID.
     *
     * @param value the UUID value, must not be null
     * @return a new TenantId
     * @throws NullPointerException if value is null
     */
    public static TenantId of(UUID value) {
        return new TenantId(Objects.requireNonNull(value, "TenantId value cannot be null"));
    }

    /**
     * Generates a new random TenantId.
     *
     * @return a new TenantId with a random UUID
     */
    public static TenantId generate() {
        return new TenantId(UUID.randomUUID());
    }

    /**
     * Creates a TenantId from a string representation.
     *
     * @param value the string representation of a UUID
     * @return a new TenantId
     * @throws IllegalArgumentException if the string is not a valid UUID
     */
    public static TenantId fromString(String value) {
        return new TenantId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}