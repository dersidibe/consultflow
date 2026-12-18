package com.consultflow.shared.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing an organization identifier.
 * In the current implementation, this is equivalent to TenantId but provides
 * semantic clarity for domain modeling.
 */
public record OrganizationId(UUID value) {

    /**
     * Creates a new OrganizationId from a UUID.
     *
     * @param value the UUID value, must not be null
     * @return a new OrganizationId
     * @throws NullPointerException if value is null
     */
    public static OrganizationId of(UUID value) {
        return new OrganizationId(Objects.requireNonNull(value, "OrganizationId value cannot be null"));
    }

    /**
     * Generates a new random OrganizationId.
     *
     * @return a new OrganizationId with a random UUID
     */
    public static OrganizationId generate() {
        return new OrganizationId(UUID.randomUUID());
    }

    /**
     * Creates an OrganizationId from a string representation.
     *
     * @param value the string representation of a UUID
     * @return a new OrganizationId
     * @throws IllegalArgumentException if the string is not a valid UUID
     */
    public static OrganizationId fromString(String value) {
        return new OrganizationId(UUID.fromString(value));
    }

    /**
     * Converts this OrganizationId to a TenantId.
     *
     * @return the equivalent TenantId
     */
    public TenantId toTenantId() {
        return TenantId.of(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}