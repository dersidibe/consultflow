package com.consultflow.shared.audit;

import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.infrastructure.persistence.TenantAwareRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for audit log entities.
 * <p>
 * Extends TenantAwareRepository to automatically apply tenant isolation.
 * Provides additional query methods for audit log analysis.
 */
public interface AuditLogRepository extends TenantAwareRepository<AuditLog, UUID> {

    /**
     * Finds audit logs by actor ID within the current tenant.
     *
     * @param actorId the actor ID
     * @param pageable pagination
     * @return page of audit logs
     */
    Page<AuditLog> findByActorId(UUID actorId, Pageable pageable);

    /**
     * Finds audit logs by resource type and resource ID within the current tenant.
     *
     * @param resourceType the resource type
     * @param resourceId the resource ID
     * @param pageable pagination
     * @return page of audit logs
     */
    Page<AuditLog> findByResourceTypeAndResourceId(String resourceType, UUID resourceId, Pageable pageable);

    /**
     * Finds audit logs by action within the current tenant.
     *
     * @param action the action
     * @param pageable pagination
     * @return page of audit logs
     */
    Page<AuditLog> findByAction(String action, Pageable pageable);

    /**
     * Finds failed audit logs within the current tenant.
     *
     * @param pageable pagination
     * @return page of failed audit logs
     */
    Page<AuditLog> findBySuccessFalse(Pageable pageable);

    /**
     * Finds audit logs within a time range for the current tenant.
     *
     * @param start start timestamp (inclusive)
     * @param end end timestamp (inclusive)
     * @param pageable pagination
     * @return page of audit logs
     */
    @Query("SELECT a FROM AuditLog a WHERE a.timestamp BETWEEN :start AND :end")
    Page<AuditLog> findByTimestampBetween(@Param("start") Instant start, @Param("end") Instant end, Pageable pageable);

    /**
     * Counts audit logs by action for the current tenant.
     *
     * @return list of action counts
     */
    @Query("SELECT a.action, COUNT(a) FROM AuditLog a GROUP BY a.action")
    List<Object[]> countByAction();

    /**
     * Finds recent audit logs for a specific tenant (platform admin only).
     *
     * @param tenantId the tenant ID
     * @param limit maximum results
     * @return list of audit logs
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId ORDER BY a.timestamp DESC")
    List<AuditLog> findRecentByTenantId(@Param("tenantId") UUID tenantId, Pageable limit);

    /**
     * Checks if any audit logs exist for a resource (for referential integrity).
     *
     * @param resourceType the resource type
     * @param resourceId the resource ID
     * @return true if audit logs exist
     */
    boolean existsByResourceTypeAndResourceId(String resourceType, UUID resourceId);
}