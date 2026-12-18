package com.consultflow.shared.audit;

import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Audit log entity for tracking security-relevant events.
 * <p>
 * Captures actor, action, resource, and context for compliance and debugging.
 * Tenant isolation enforced via RLS policy on tenant_id column.
 */
@Entity
@Table(name = "audit_logs", indexes = {
    @Index(name = "idx_audit_logs_tenant", columnList = "tenant_id"),
    @Index(name = "idx_audit_logs_actor", columnList = "actor_id"),
    @Index(name = "idx_audit_logs_resource", columnList = "resource_type, resource_id"),
    @Index(name = "idx_audit_logs_timestamp", columnList = "timestamp DESC")
})
public class AuditLog {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "actor_id")
    private UUID actorId;

    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @Column(name = "resource_type", nullable = false, length = 50)
    private String resourceType;

    @Column(name = "resource_id")
    private UUID resourceId;

    @Column(name = "resource_reference", length = 300)
    private String resourceReference;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(name = "user_agent", length = 1000)
    private String userAgent;

    @CreationTimestamp
    @Column(name = "timestamp", nullable = false, updatable = false)
    private Instant timestamp;

    @Column(name = "success", nullable = false)
    private boolean success;

    @Column(name = "failure_reason", length = 2000)
    private String failureReason;

    protected AuditLog() {
        // JPA constructor
    }

    public AuditLog(TenantId tenantId, UserId actorId, String action, String resourceType,
                    UUID resourceId, String resourceReference, Map<String, Object> metadata,
                    String ipAddress, String userAgent, boolean success, String failureReason) {
        this.tenantId = tenantId != null ? tenantId.value() : null;
        this.actorId = actorId != null ? actorId.value() : null;
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.resourceReference = resourceReference;
        this.metadata = metadata != null ? metadata : Map.of();
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.timestamp = Instant.now();
        this.success = success;
        this.failureReason = failureReason;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public UUID getActorId() {
        return actorId;
    }

    public String getAction() {
        return action;
    }

    public String getResourceType() {
        return resourceType;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public String getResourceReference() {
        return resourceReference;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getFailureReason() {
        return failureReason;
    }
}