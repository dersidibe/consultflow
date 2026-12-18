package com.consultflow.shared.security.auth;

import com.consultflow.shared.domain.valueobject.OrganizationId;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * JWT authentication filter that validates access tokens and sets up Spring Security context.
 * <p>
 * Extracts the JWT from the Authorization header, validates it, and creates an
 * Authentication object with the user's principal, authorities, and tenant information.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = tokenProvider.validateAccessToken(token);
                UserPrincipal principal = buildPrincipal(claims);

                var authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    principal.getAuthorities()
                );
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (ExpiredJwtException e) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/problem+json");
                response.getWriter().write("""
                    {"type":"about:blank","title":"Token Expired","status":401,"detail":"Access token has expired"}
                    """);
                return;
            } catch (JwtException | IllegalArgumentException e) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/problem+json");
                response.getWriter().write("""
                    {"type":"about:blank","title":"Invalid Token","status":401,"detail":"Access token is invalid"}
                    """);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private UserPrincipal buildPrincipal(Claims claims) {
        String subject = claims.getSubject();
        String tenantIdStr = claims.get("tid", String.class);
        String orgIdStr = claims.get("org", String.class);
        List<String> roles = claims.get("roles", List.class);
        List<String> permissions = claims.get("permissions", List.class);
        Boolean isPlatformAdmin = claims.get("isPlatformAdmin", Boolean.class);

        UserId userId = UserId.fromString(subject);
        TenantId tenantId = tenantIdStr != null ? TenantId.fromString(tenantIdStr) : null;
        OrganizationId orgId = orgIdStr != null ? OrganizationId.fromString(orgIdStr) : null;

        List<SimpleGrantedAuthority> authorities = roles.stream()
            .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
            .collect(Collectors.toList());
        authorities.addAll(permissions.stream()
            .map(perm -> new SimpleGrantedAuthority("PERM_" + perm))
            .collect(Collectors.toList()));

        return new UserPrincipal(userId, tenantId, orgId, roles, permissions, authorities, isPlatformAdmin != null && isPlatformAdmin);
    }
}