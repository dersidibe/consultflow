package com.consultflow.shared.domain.base;

import com.consultflow.shared.domain.event.DomainEvent;
import com.consultflow.shared.domain.valueobject.CorrelationId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Base class for aggregate roots in the domain model.
 * Aggregate roots are the entry points to a consistency boundary and are responsible
 * for maintaining invariants within that boundary.
 *
 * @param <ID> the type of the aggregate's identifier
 */
public abstract class AggregateRoot<ID> {

    private final ID id;
    private final List<DomainEvent> domainEvents = new ArrayList<>();
    private CorrelationId correlationId;

    /**
     * Creates a new aggregate root with the given identifier.
     *
     * @param id the unique identifier for this aggregate
     */
    protected AggregateRoot(ID id) {
        this.id = id;
    }

    /**
     * Returns the aggregate's unique identifier.
     *
     * @return the identifier
     */
    public ID getId() {
        return id;
    }

    /**
     * Returns an unmodifiable view of the domain events raised by this aggregate.
     *
     * @return the list of domain events
     */
    public List<DomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    /**
     * Registers a domain event to be published when the transaction commits.
     *
     * @param event the domain event to register
     */
    protected void registerEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    /**
     * Clears all registered domain events.
     * Typically called after events have been published.
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }

    /**
     * Sets the correlation ID for this aggregate's operations.
     * Used for tracing requests across service boundaries.
     *
     * @param correlationId the correlation ID
     */
    public void setCorrelationId(CorrelationId correlationId) {
        this.correlationId = correlationId;
    }

    /**
     * Returns the correlation ID for this aggregate's operations.
     *
     * @return the correlation ID, or a new one if not set
     */
    public CorrelationId getCorrelationId() {
        if (correlationId == null) {
            correlationId = CorrelationId.generate();
        }
        return correlationId;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        AggregateRoot<?> that = (AggregateRoot<?>) obj;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}