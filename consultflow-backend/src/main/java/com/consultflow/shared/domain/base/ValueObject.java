package com.consultflow.shared.domain.base;

/**
 * Marker interface for value objects in the domain model.
 * Value objects are immutable objects defined by their attributes rather than identity.
 * <p>
 * In modern Java, value objects are best implemented as {@code record} types,
 * which provide immutability, value-based equality, and concise syntax automatically.
 * This interface serves as a marker for documentation and potential future tooling.
 */
public interface ValueObject {
    // Marker interface - no methods required
    // Implementations should be records or immutable classes with proper equals/hashCode
}