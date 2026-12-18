package com.consultflow.shared.domain.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Spring-based implementation of domain event publishing.
 * Delegates to Spring's ApplicationEventPublisher for async event handling.
 */
@Component
public class EventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public EventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    /**
     * Publishes a domain event asynchronously.
     * Event listeners annotated with {@link org.springframework.context.event.EventListener}
     * will receive the event.
     *
     * @param event the domain event to publish
     */
    public void publish(DomainEvent event) {
        applicationEventPublisher.publishEvent(event);
    }
}