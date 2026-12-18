package com.consultflow.shared.domain.base;

import java.util.Objects;
import java.util.UUID;

/**
 * Base class for entities in the domain model.
 * Entities have a distinct identity that persists over time and different states.
 *
 * @param <ID> the type of the entity's identifier
 */
public abstract class Entity<ID> {

    private final ID id;

    /**
     * Creates a new entity with the given identifier.
     *
     * @param id the unique identifier for this entity
     */
    protected Entity(ID id) {
        this.id = id;
    }

    /**
     * Returns the entity's unique identifier.
     *
     * @return the identifier
     */
    public ID getId() {
        return id;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Entity<?> entity = (Entity<?>) obj;
        return Objects.equals(id, entity.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}