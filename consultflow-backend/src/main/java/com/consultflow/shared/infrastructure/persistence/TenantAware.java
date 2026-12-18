package com.consultflow.shared.infrastructure.persistence;

import com.consultflow.shared.domain.valueobject.TenantId;

/**
 * Marker interface for entities that are tenant-aware.
 * <p>
 * Entities implementing this interface have a tenantId field that is used
 * for multi-tenant isolation. The {@link BaseJpaRepository} automatically
 * sets the tenant ID from context when saving new entities.
 */
public interface TenantAware {

    /**
     * Returns the tenant ID associated with this entity.
     *
     * @return the tenant ID, or null if not set
     */
    TenantId getTenantId();

    /**
     * Sets the tenant ID for this entity.
     * Typically called automatically by the repository when persisting new entities.
     *
     * @param tenantId the tenant ID to set
     */
    void setTenantId(TenantId tenantId);
}