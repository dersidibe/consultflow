package com.consultflow.identity.application;

import com.consultflow.identity.api.dto.LoginRequest;
import com.consultflow.identity.api.dto.LoginResponse;
import com.consultflow.identity.api.dto.RefreshTokenRequest;
import com.consultflow.identity.api.dto.RegisterRequest;
import com.consultflow.identity.domain.AuthenticationService;
import com.consultflow.identity.domain.User;
import com.consultflow.identity.infrastructure.persistence.RefreshTokenRepository;
import com.consultflow.identity.infrastructure.persistence.UserRepository;
import com.consultflow.organization.infrastructure.persistence.OrganizationRepository;
import com.consultflow.shared.audit.Audited;
import com.consultflow.shared.domain.valueobject.OrganizationId;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import com.consultflow.shared.domain.exception.ConflictException;
import com.consultflow.shared.domain.exception.EntityNotFoundException;
import com.consultflow.shared.domain.exception.UnauthorizedAccessException;
import com.consultflow.shared.security.auth.JwtTokenProvider;
import com.consultflow.shared.security.auth.UserPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementation of AuthenticationService.
 * <p>
 * Handles user authentication, registration, token management, and logout.
 * Uses BCrypt for password hashing and JWT for token generation.
 */
@Service
@Transactional
public class AuthenticationServiceImpl implements AuthenticationService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OrganizationRepository organizationRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    public AuthenticationServiceImpl(UserRepository userRepository,
                                     RefreshTokenRepository refreshTokenRepository,
                                     OrganizationRepository organizationRepository,
                                     JwtTokenProvider jwtTokenProvider,
                                     PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.organizationRepository = organizationRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Audited(action = "LOGIN", resourceType = "USER", includeRequest = true, includeResponse = false)
    public LoginResponse login(LoginRequest request) {
        // Find user by email (across all tenants for login)
        User user = userRepository.findByEmailIgnoreTenant(request.email())
            .orElseThrow(() -> new UnauthorizedAccessException("Invalid credentials"));

        // Check if user is active
        if (!user.isActive()) {
            throw new UnauthorizedAccessException("Account is locked or inactive");
        }

        // Verify password
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedLogin();
            userRepository.save(user);
            throw new UnauthorizedAccessException("Invalid credentials");
        }

        // Successful login - reset failed attempts
        user.updateLastLogin();
        userRepository.save(user);

        // Get tenant and organization
        TenantId tenantId = user.getTenantId();
        OrganizationId organizationId = user.getOrganizationId();

        // Get roles and permissions from user
        List<String> roles = List.copyOf(user.getRoles());
        List<String> permissions = List.copyOf(user.getPermissions());

        // Create tokens
        UUID familyId = UUID.randomUUID();
        String accessToken = jwtTokenProvider.createAccessToken(
            user.getId(), tenantId, organizationId, roles, permissions, user.hasRole("ROLE_PLATFORM_ADMIN")
        );
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getId(), familyId);

        // Store refresh token hash
        storeRefreshToken(user.getId(), familyId, refreshToken);

        // Get tenant name
        String tenantName = organizationRepository.findById(tenantId.value())
            .map(org -> org.getName())
            .orElse("Unknown");

        return new LoginResponse(
            accessToken,
            refreshToken,
            jwtTokenProvider.getAccessTokenExpiryMs() / 1000,
            "Bearer",
            user.getId(),
            user.getEmail(),
            user.getFullName(),
            tenantId,
            tenantName,
            roles,
            permissions,
            user.hasRole("ROLE_PLATFORM_ADMIN")
        );
    }

    @Override
    @Audited(action = "REGISTER", resourceType = "USER", includeRequest = true, includeResponse = true)
    public UserId register(RegisterRequest request) {
        // Check if email already exists
        if (userRepository.existsByEmailIgnoreTenant(request.email())) {
            throw new ConflictException("Email already registered");
        }

        // Create organization (tenant)
        com.consultflow.organization.domain.Organization organization =
            com.consultflow.organization.domain.Organization.create(
                request.organizationName(),
                request.email()
            );
        organizationRepository.save(organization);

        TenantId tenantId = organization.getId().toTenantId();
        OrganizationId orgId = organization.getId();

        // Hash password
        String passwordHash = passwordEncoder.encode(request.password());

        // Create user
        User user = new User(
            UserId.generate(),
            request.email(),
            passwordHash,
            request.firstName(),
            request.lastName(),
            tenantId,
            orgId
        );

        // Assign default role (ORGANIZATION_OWNER for first user)
        user.addRole("ROLE_ORGANIZATION_OWNER");

        // Add permissions from role
        // In a real implementation, this would be loaded from role_permissions table
        user.addPermission("ORGANIZATION_READ");
        user.addPermission("ORGANIZATION_UPDATE");
        user.addPermission("ORGANIZATION_SETTINGS");
        user.addPermission("USER_INVITE");
        user.addPermission("USER_ROLE_ASSIGN");
        user.addPermission("PROJECT_READ");
        user.addPermission("PROJECT_CREATE");
        user.addPermission("CLIENT_READ");
        user.addPermission("CLIENT_CREATE");
        user.addPermission("REPORT_READ");

        userRepository.save(user);

        return user.getId();
    }

    @Override
    @Audited(action = "TOKEN_REFRESH", resourceType = "USER", includeRequest = false, includeResponse = false)
    public LoginResponse refreshToken(RefreshTokenRequest request) {
        // Validate refresh token
        var claims = jwtTokenProvider.validateRefreshToken(request.refreshToken());
        UserId userId = UserId.fromString(claims.getSubject());
        String familyIdStr = claims.get("familyId", String.class);
        UUID familyId = UUID.fromString(familyIdStr);

        // Check if refresh token exists and is not revoked
        var storedToken = refreshTokenRepository.findByFamilyId(familyId)
            .orElseThrow(() -> new UnauthorizedAccessException("Refresh token revoked"));

        // Check for token reuse (rotation)
        String tokenHash = hashToken(request.refreshToken());
        if (!tokenHash.equals(storedToken.getTokenHash())) {
            // Token reuse detected - revoke entire family
            refreshTokenRepository.revokeFamily(familyId);
            throw new UnauthorizedAccessException("Refresh token reuse detected");
        }

        // Revoke old token
        refreshTokenRepository.revokeToken(storedToken.getId());

        // Get user
        User user = userRepository.findById(userId.value())
            .orElseThrow(() -> new EntityNotFoundException("User", userId.toString()));

        // Check if user is still active
        if (!user.isActive()) {
            throw new UnauthorizedAccessException("Account is locked or inactive");
        }

        // Create new token family
        UUID newFamilyId = UUID.randomUUID();
        TenantId tenantId = user.getTenantId();
        OrganizationId organizationId = user.getOrganizationId();
        List<String> roles = List.copyOf(user.getRoles());
        List<String> permissions = List.copyOf(user.getPermissions());

        String newAccessToken = jwtTokenProvider.createAccessToken(
            user.getId(), tenantId, organizationId, roles, permissions, user.hasRole("ROLE_PLATFORM_ADMIN")
        );
        String newRefreshToken = jwtTokenProvider.createRefreshToken(user.getId(), newFamilyId);

        // Store new refresh token hash
        storeRefreshToken(user.getId(), newFamilyId, newRefreshToken);

        // Get tenant name
        String tenantName = organizationRepository.findById(tenantId.value())
            .map(org -> org.getName())
            .orElse("Unknown");

        return new LoginResponse(
            newAccessToken,
            newRefreshToken,
            jwtTokenProvider.getAccessTokenExpiryMs() / 1000,
            "Bearer",
            user.getId(),
            user.getEmail(),
            user.getFullName(),
            tenantId,
            tenantName,
            roles,
            permissions,
            user.hasRole("ROLE_PLATFORM_ADMIN")
        );
    }

    @Override
    @Audited(action = "LOGOUT", resourceType = "USER", includeRequest = false, includeResponse = false)
    public void logout(UserId userId, TenantId tenantId) {
        // The actual user is extracted from security context in the controller
        // For service method, we need to get it from context
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            UserId currentUserId = principal.userId();

            // Revoke all refresh tokens for this user
            refreshTokenRepository.revokeAllForUser(currentUserId.value());
        }
    }

    @Override
    public UserPrincipal validateAccessToken(String accessToken) {
        var claims = jwtTokenProvider.validateAccessToken(accessToken);
        UserId userId = UserId.fromString(claims.getSubject());
        TenantId tenantId = TenantId.of(UUID.fromString(claims.get("tid", String.class)));
        OrganizationId organizationId = OrganizationId.of(UUID.fromString(claims.get("org", String.class)));
        List<String> roles = claims.get("roles", List.class);
        List<String> permissions = claims.get("permissions", List.class);
        boolean isPlatformAdmin = claims.get("isPlatformAdmin", Boolean.class);

        return new UserPrincipal(
            userId, tenantId, organizationId,
            roles, permissions,
            roles.stream().map(r -> new org.springframework.security.core.authority.SimpleGrantedAuthority(r)).collect(Collectors.toSet()),
            isPlatformAdmin
        );
    }

    private void storeRefreshToken(UserId userId, UUID familyId, String refreshToken) {
        String tokenHash = hashToken(refreshToken);
        Instant expiry = Instant.now().plusMillis(jwtTokenProvider.getRefreshTokenExpiryMs());

        com.consultflow.identity.infrastructure.persistence.RefreshToken token =
            new com.consultflow.identity.infrastructure.persistence.RefreshToken(
                userId.value(), familyId, tokenHash, expiry
            );
        refreshTokenRepository.save(token);
    }

    private String hashToken(String token) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash token", e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}