package com.consultflow.shared.tenant;

import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.security.auth.UserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Interface for resolving the tenant ID from the current authentication.
 * <p>
 * Implementations extract the tenant ID from the authenticated user's
 * organization membership. The default implementation reads from the
 * UserPrincipal stored in the Spring Security context.
 */
@FunctionalInterface
public interface TenantResolver {

    /**
     * Resolves the tenant ID from the current authentication.
     *
     * @return the tenant ID, or null if not authenticated or no tenant
     */
    TenantId resolve();

    /**
     * Default implementation that extracts tenant ID from UserPrincipal.
     */
    static TenantResolver fromSecurityContext() {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof UserPrincipal principal) {
                return principal.tenantId();
            }
            return null;
        };
    }
}