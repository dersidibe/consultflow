package com.consultflow.shared.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base interface for all domain events in ConsultFlow.
 * Domain events represent something significant that happened in the domain
 * and are used for cross-module communication and eventual consistency.
 */
public interface DomainEvent {

    /**
     * Returns the unique identifier for this event occurrence.
     *
     * @return the event ID
     */
    UUID getEventId();

    /**
     * Returns the timestamp when the event occurred.
     *
     * @return the occurrence timestamp
     */
    Instant getOccurredAt();

    /**
     * Returns the tenant ID associated with this event.
     * Used for multi-tenant event routing and isolation.
     *
     * @return the tenant ID
     */
    UUID getTenantId();
}