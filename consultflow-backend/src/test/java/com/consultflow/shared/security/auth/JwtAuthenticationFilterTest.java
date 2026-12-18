package com.consultflow.shared.security.auth;

import com.consultflow.shared.domain.valueobject.OrganizationId;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for JwtAuthenticationFilter.
 * Tests JWT token extraction, validation, and SecurityContext population.
 */
class JwtAuthenticationFilterTest {

    private JwtAuthenticationFilter filter;
    private JwtTokenProvider jwtTokenProvider;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain chain;
    private SecretKey secretKey;
    private String base64Secret;

    @BeforeEach
    void setUp() throws Exception {
        base64Secret = "test-secret-key-for-testing-only-min-256-bits-test-secret-key-for-testing-only-min-256-bits";
        byte[] keyBytes = base64Secret.getBytes(StandardCharsets.UTF_8);
        secretKey = Keys.hmacShaKeyFor(keyBytes);

        jwtTokenProvider = new JwtTokenProvider();
        // Initialize via reflection
        java.lang.reflect.Field field = JwtTokenProvider.class.getDeclaredField("secret");
        field.setAccessible(true);
        field.set(jwtTokenProvider, base64Secret);

        java.lang.reflect.Field accessExpiryField = JwtTokenProvider.class.getDeclaredField("accessTokenExpiryMs");
        accessExpiryField.setAccessible(true);
        accessExpiryField.set(jwtTokenProvider, 900000L);

        java.lang.reflect.Field refreshExpiryField = JwtTokenProvider.class.getDeclaredField("refreshTokenExpiryMs");
        refreshExpiryField.setAccessible(true);
        refreshExpiryField.set(jwtTokenProvider, 604800000L);

        java.lang.reflect.Field issuerField = JwtTokenProvider.class.getDeclaredField("issuer");
        issuerField.setAccessible(true);
        issuerField.set(jwtTokenProvider, "consultflow");

        java.lang.reflect.Method postConstruct = JwtTokenProvider.class.getDeclaredMethod("init");
        postConstruct.setAccessible(true);
        postConstruct.invoke(jwtTokenProvider);

        filter = new JwtAuthenticationFilter(jwtTokenProvider);
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        PrintWriter writer = new PrintWriter(new StringWriter());
        when(response.getWriter()).thenReturn(writer);
        chain = mock(FilterChain.class);
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAuthenticateValidAccessToken() throws IOException, ServletException {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        String accessToken = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + accessToken);

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().isAuthenticated()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isInstanceOf(UserPrincipal.class);

        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertThat(principal.userId()).isEqualTo(userId);
        assertThat(principal.tenantId()).isEqualTo(tenantId);
        assertThat(principal.organizationId()).isEqualTo(orgId);
        assertThat(principal.getAuthorities()).hasSize(2);
        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenNoAuthorizationHeader() throws IOException, ServletException {
        when(request.getHeader("Authorization")).thenReturn(null);

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenAuthorizationHeaderNotBearer() throws IOException, ServletException {
        when(request.getHeader("Authorization")).thenReturn("Basic dXNlcjpwYXNz");

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenBearerTokenEmpty() throws IOException, ServletException {
        when(request.getHeader("Authorization")).thenReturn("Bearer ");

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void shouldNotAuthenticateInvalidToken() throws IOException, ServletException {
        when(request.getHeader("Authorization")).thenReturn("Bearer invalid.token.string");

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void shouldNotAuthenticateExpiredToken() throws IOException, ServletException {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        String expiredToken = createExpiredToken(userId, tenantId, orgId, roles, permissions);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + expiredToken);

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void shouldNotAuthenticateTokenWithWrongIssuer() throws IOException, ServletException {
        String wrongIssuerToken = createTokenWithWrongIssuer();

        when(request.getHeader("Authorization")).thenReturn("Bearer " + wrongIssuerToken);

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void shouldSetPlatformAdminInPrincipal() throws IOException, ServletException {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_PLATFORM_ADMIN");
        List<String> permissions = List.of("*");

        String accessToken = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, true);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + accessToken);

        filter.doFilterInternal(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertThat(principal.isPlatformAdmin()).isTrue();
    }

    @Test
    void shouldExtractMultipleRoles() throws IOException, ServletException {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER", "ROLE_ADMIN", "ROLE_MANAGER");
        List<String> permissions = List.of("READ_PROJECTS", "WRITE_PROJECTS");

        String accessToken = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + accessToken);

        filter.doFilterInternal(request, response, chain);

        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertThat(principal.getAuthorities()).hasSize(5);
        assertThat(principal.getAuthorities()).extracting("authority")
            .containsExactlyInAnyOrder("ROLE_ROLE_USER", "ROLE_ROLE_ADMIN", "ROLE_ROLE_MANAGER", "PERM_READ_PROJECTS", "PERM_WRITE_PROJECTS");
    }

    private String createExpiredToken(UserId userId, TenantId tenantId, OrganizationId orgId,
                                       List<String> roles, List<String> permissions) {
        Instant now = Instant.now();
        Instant expiry = now.minusSeconds(60);

        return Jwts.builder()
            .issuer("consultflow")
            .subject(userId.toString())
            .claim("tid", tenantId.toString())
            .claim("org", orgId.toString())
            .claim("roles", roles)
            .claim("permissions", permissions)
            .claim("isPlatformAdmin", false)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(secretKey)
            .compact();
    }

    private String createTokenWithWrongIssuer() {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(3600);

        return Jwts.builder()
            .issuer("wrong-issuer")
            .subject(userId.toString())
            .claim("tid", tenantId.toString())
            .claim("org", orgId.toString())
            .claim("roles", roles)
            .claim("permissions", permissions)
            .claim("isPlatformAdmin", false)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(secretKey)
            .compact();
    }
}