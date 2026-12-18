package com.consultflow.shared.tenant;

import com.consultflow.shared.domain.valueobject.OrganizationId;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import com.consultflow.shared.security.auth.UserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TenantResolutionFilter.
 * Tests tenant context resolution from authenticated user principal.
 */
class TenantResolutionFilterIntegrationTest {

    private TenantResolutionFilter filter;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain chain;
    private TenantResolver tenantResolver;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        tenantResolver = TenantResolver.fromSecurityContext();
        jdbcTemplate = mock(JdbcTemplate.class);
        filter = new TenantResolutionFilter(tenantResolver, jdbcTemplate);
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        chain = mock(FilterChain.class);
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldSetTenantContextFromUserPrincipal() throws IOException, ServletException {
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        UserPrincipal principal = createUserPrincipal(tenantId, false);
        SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        filter.doFilter(request, response, chain);

        assertThat(TenantContext.getTenantId()).isEqualTo(tenantId);
        assertThat(TenantContext.isPlatformAdmin()).isFalse();
        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldSetPlatformAdminContext() throws IOException, ServletException {
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        UserPrincipal principal = createUserPrincipal(tenantId, true);
        SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        filter.doFilter(request, response, chain);

        assertThat(TenantContext.getTenantId()).isEqualTo(tenantId);
        assertThat(TenantContext.isPlatformAdmin()).isTrue();
        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldNotSetTenantWhenNoAuthentication() throws IOException, ServletException {
        filter.doFilter(request, response, chain);

        assertThat(TenantContext.getTenantIdOrNull()).isNull();
        assertThat(TenantContext.isPlatformAdmin()).isFalse();
        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldNotSetTenantWhenPrincipalNotUserPrincipal() throws IOException, ServletException {
        SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("anonymous", null)
        );

        filter.doFilter(request, response, chain);

        assertThat(TenantContext.getTenantIdOrNull()).isNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldClearContextAfterRequest() throws IOException, ServletException {
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        UserPrincipal principal = createUserPrincipal(tenantId, false);
        SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        filter.doFilter(request, response, chain);

        // Context should be cleared after request
        assertThat(TenantContext.getTenantIdOrNull()).isNull();
        assertThat(TenantContext.isPlatformAdmin()).isFalse();
        verify(jdbcTemplate).execute("SET LOCAL app.current_tenant = ''");
        verify(jdbcTemplate).execute("SET LOCAL app.is_platform_admin = FALSE");
    }

    @Test
    void shouldSetRLSSessionVariables() throws IOException, ServletException {
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        UserPrincipal principal = createUserPrincipal(tenantId, false);
        SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        filter.doFilter(request, response, chain);

        verify(jdbcTemplate).execute("SET LOCAL app.current_tenant = '" + tenantId.value() + "'");
        verify(jdbcTemplate).execute("SET LOCAL app.is_platform_admin = false");
    }

    @Test
    void shouldSetRLSSessionVariablesForPlatformAdmin() throws IOException, ServletException {
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        UserPrincipal principal = createUserPrincipal(tenantId, true);
        SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        filter.doFilter(request, response, chain);

        verify(jdbcTemplate).execute("SET LOCAL app.current_tenant = '" + tenantId.value() + "'");
        verify(jdbcTemplate).execute("SET LOCAL app.is_platform_admin = true");
    }

    private UserPrincipal createUserPrincipal(TenantId tenantId, boolean isPlatformAdmin) {
        UserId userId = UserId.generate();
        OrganizationId orgId = OrganizationId.of(tenantId.value());
        return new UserPrincipal(
            userId,
            tenantId,
            orgId,
            List.of("ROLE_USER"),
            List.of("READ_PROJECTS"),
            List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER")),
            isPlatformAdmin
        );
    }
}