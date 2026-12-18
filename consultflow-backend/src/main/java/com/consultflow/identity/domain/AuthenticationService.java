package com.consultflow.identity.domain;

import com.consultflow.identity.api.dto.LoginRequest;
import com.consultflow.identity.api.dto.LoginResponse;
import com.consultflow.identity.api.dto.RefreshTokenRequest;
import com.consultflow.identity.api.dto.RegisterRequest;
import com.consultflow.shared.audit.Audited;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;

/**
 * Domain service for authentication operations.
 * <p>
 * Handles user login, registration, token refresh, and logout.
 * All methods are audited for security compliance.
 */
public interface AuthenticationService {

    /**
     * Authenticates a user with email and password.
     *
     * @param request the login request
     * @return login response with access and refresh tokens
     * @throws com.consultflow.shared.domain.exception.UnauthorizedAccessException if credentials are invalid
     */
    @Audited(action = "LOGIN", resourceType = "USER", includeRequest = true, includeResponse = false)
    LoginResponse login(LoginRequest request);

    /**
     * Registers a new user.
     *
     * @param request the registration request
     * @return the created user ID
     * @throws com.consultflow.shared.domain.exception.ConflictException if email already exists
     */
    @Audited(action = "REGISTER", resourceType = "USER", includeRequest = true, includeResponse = true)
    UserId register(RegisterRequest request);

    /**
     * Refreshes an access token using a refresh token.
     *
     * @param request the refresh token request
     * @return new login response with rotated tokens
     * @throws com.consultflow.shared.domain.exception.UnauthorizedAccessException if refresh token is invalid, expired, or reused
     */
    @Audited(action = "TOKEN_REFRESH", resourceType = "USER", includeRequest = false, includeResponse = false)
    LoginResponse refreshToken(RefreshTokenRequest request);

    /**
     * Logs out a user by revoking their refresh token.
     *
     * @param userId the user ID
     * @param tenantId the tenant ID
     */
    @Audited(action = "LOGOUT", resourceType = "USER", includeRequest = false, includeResponse = false)
    void logout(UserId userId, TenantId tenantId);

    /**
     * Validates an access token and returns user principal.
     *
     * @param accessToken the access token
     * @return user principal if valid
     */
    com.consultflow.shared.security.auth.UserPrincipal validateAccessToken(String accessToken);
}