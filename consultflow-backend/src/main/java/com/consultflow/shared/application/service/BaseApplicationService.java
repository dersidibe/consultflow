package com.consultflow.shared.application.service;

import com.consultflow.shared.domain.event.DomainEvent;
import com.consultflow.shared.domain.event.EventPublisher;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base class for application services providing common functionality.
 * <p>
 * Provides transactional event publishing - events are published after the
 * transaction commits successfully.
 */
public abstract class BaseApplicationService {

    private final EventPublisher eventPublisher;

    protected BaseApplicationService(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * Publishes a domain event after the current transaction commits.
     * Uses Spring's transaction synchronization to ensure events are only
     * published on successful transaction completion.
     *
     * @param event the domain event to publish
     */
    @Transactional
    protected void publishEvent(DomainEvent event) {
        // The event will be published after transaction commit via
        // Spring's TransactionSynchronizationManager
        eventPublisher.publish(event);
    }
}