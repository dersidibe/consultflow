package com.consultflow.shared.security.auth;

import com.consultflow.shared.domain.valueobject.OrganizationId;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Spring Security UserDetails implementation for ConsultFlow.
 * <p>
 * Contains the authenticated user's identity, tenant context, roles, and permissions.
 * Used by {@link JwtAuthenticationFilter} to populate the SecurityContext.
 */
public class UserPrincipal implements UserDetails {

    private final UserId userId;
    private final TenantId tenantId;
    private final OrganizationId organizationId;
    private final List<String> roles;
    private final List<String> permissions;
    private final Collection<? extends GrantedAuthority> authorities;
    private final boolean isPlatformAdmin;

    public UserPrincipal(UserId userId, TenantId tenantId, OrganizationId organizationId,
                         List<String> roles, List<String> permissions,
                         Collection<? extends GrantedAuthority> authorities, boolean isPlatformAdmin) {
        this.userId = userId;
        this.tenantId = tenantId;
        this.organizationId = organizationId;
        this.roles = roles;
        this.permissions = permissions;
        this.authorities = authorities;
        this.isPlatformAdmin = isPlatformAdmin;
    }

    public UserId userId() {
        return userId;
    }

    public TenantId tenantId() {
        return tenantId;
    }

    public OrganizationId organizationId() {
        return organizationId;
    }

    public List<String> roles() {
        return roles;
    }

    public List<String> permissions() {
        return permissions;
    }

    public Collection<? extends GrantedAuthority> authorities() {
        return authorities;
    }

    public boolean isPlatformAdmin() {
        return isPlatformAdmin;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getUsername() {
        return userId.toString();
    }

    @Override
    public String getPassword() {
        return ""; // Not used for JWT authentication
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    /**
     * Checks if the user has a specific role.
     *
     * @param role the role to check (e.g., "PROJECT_MANAGER")
     * @return true if the user has the role
     */
    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    /**
     * Checks if the user has a specific permission.
     *
     * @param permission the permission to check (e.g., "PROJECT_READ")
     * @return true if the user has the permission
     */
    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    /**
     * Checks if the user has any of the given roles.
     *
     * @param roles the roles to check
     * @return true if the user has at least one of the roles
     */
    public boolean hasAnyRole(List<String> roles) {
        return this.roles.stream().anyMatch(roles::contains);
    }

    /**
     * Checks if the user has any of the given permissions.
     *
     * @param permissions the permissions to check
     * @return true if the user has at least one of the permissions
     */
    public boolean hasAnyPermission(List<String> permissions) {
        return this.permissions.stream().anyMatch(permissions::contains);
    }
}