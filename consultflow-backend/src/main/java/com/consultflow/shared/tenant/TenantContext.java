package com.consultflow.shared.tenant;

import com.consultflow.shared.domain.valueobject.TenantId;

import java.util.Objects;

/**
 * Thread-local context holder for the current tenant.
 * <p>
 * Used by the {@link TenantResolutionFilter} to store the tenant ID resolved
 * from the authenticated user's organization membership. The tenant ID is then
 * used by repositories and services to enforce tenant isolation.
 * <p>
 * This class is not thread-safe for concurrent access to different tenants -
 * each request thread should have its own tenant context.
 */
public final class TenantContext {

    private static final ThreadLocal<TenantId> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> PLATFORM_ADMIN = new ThreadLocal<>();

    private TenantContext() {
        // Utility class
    }

    /**
     * Sets the current tenant ID for the executing thread.
     *
     * @param tenantId the tenant ID, must not be null
     * @throws NullPointerException if tenantId is null
     */
    public static void setTenantId(TenantId tenantId) {
        TENANT_ID.set(Objects.requireNonNull(tenantId, "TenantId cannot be null"));
    }

    /**
     * Returns the current tenant ID for the executing thread.
     *
     * @return the current tenant ID
     * @throws IllegalStateException if the tenant context has not been initialized
     */
    public static TenantId getTenantId() {
        TenantId id = TENANT_ID.get();
        if (id == null) {
            throw new IllegalStateException(
                "Tenant context not initialized. Ensure TenantResolutionFilter runs before accessing TenantContext."
            );
        }
        return id;
    }

    /**
     * Returns the current tenant ID if set, or null if not initialized.
     *
     * @return the current tenant ID or null
     */
    public static TenantId getTenantIdOrNull() {
        return TENANT_ID.get();
    }

    /**
     * Sets whether the current user is a platform administrator.
     *
     * @param isPlatformAdmin true if the user is a platform admin
     */
    public static void setPlatformAdmin(boolean isPlatformAdmin) {
        PLATFORM_ADMIN.set(isPlatformAdmin);
    }

    /**
     * Returns whether the current user is a platform administrator.
     *
     * @return true if the user is a platform admin, false otherwise
     */
    public static boolean isPlatformAdmin() {
        return Boolean.TRUE.equals(PLATFORM_ADMIN.get());
    }

    /**
     * Clears the tenant context for the executing thread.
     * Should be called in a finally block after request processing.
     */
    public static void clear() {
        TENANT_ID.remove();
        PLATFORM_ADMIN.remove();
    }
}