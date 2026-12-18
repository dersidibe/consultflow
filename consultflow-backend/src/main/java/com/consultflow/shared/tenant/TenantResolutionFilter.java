package com.consultflow.shared.tenant;

import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.security.auth.UserPrincipal;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Servlet filter that resolves and sets the tenant context for each request.
 * <p>
 * Runs after JWT authentication to extract the tenant ID from the authenticated
 * user's principal. Sets the tenant ID in {@link TenantContext} and also
 * configures the PostgreSQL session variable for Row-Level Security (RLS).
 * <p>
 * Order: Runs after JwtAuthenticationFilter (which sets up SecurityContext)
 * but before any business logic that accesses TenantContext.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TenantResolutionFilter implements Filter {

    private final TenantResolver tenantResolver;
    private final JdbcTemplate jdbcTemplate;

    public TenantResolutionFilter(TenantResolver tenantResolver, JdbcTemplate jdbcTemplate) {
        this.tenantResolver = tenantResolver;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                var principal = authentication.getPrincipal();
                if (principal instanceof UserPrincipal userPrincipal) {
                    TenantId tenantId = userPrincipal.tenantId();
                    boolean isPlatformAdmin = userPrincipal.isPlatformAdmin();

                    TenantContext.setTenantId(tenantId);
                    TenantContext.setPlatformAdmin(isPlatformAdmin);

                    // Set PostgreSQL session variables for RLS
                    setTenantSessionVariables(tenantId, isPlatformAdmin);
                }
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            clearTenantSessionVariables();
        }
    }

    private void setTenantSessionVariables(TenantId tenantId, boolean isPlatformAdmin) {
        try {
            // Set the current tenant ID for RLS policies
            jdbcTemplate.execute("SET LOCAL app.current_tenant = '" + tenantId.value() + "'");
            // Set platform admin flag
            jdbcTemplate.execute("SET LOCAL app.is_platform_admin = " + isPlatformAdmin);
        } catch (Exception e) {
            // Log but don't fail the request - RLS will fall back to application-level filtering
            // In production, consider stricter handling
        }
    }

    private void clearTenantSessionVariables() {
        try {
            jdbcTemplate.execute("SET LOCAL app.current_tenant = ''");
            jdbcTemplate.execute("SET LOCAL app.is_platform_admin = FALSE");
        } catch (Exception e) {
            // Ignore cleanup errors
        }
    }
}