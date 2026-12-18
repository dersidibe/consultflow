package com.consultflow.identity.api;

import com.consultflow.identity.api.dto.LoginRequest;
import com.consultflow.identity.api.dto.LoginResponse;
import com.consultflow.identity.api.dto.RefreshTokenRequest;
import com.consultflow.identity.api.dto.RegisterRequest;
import com.consultflow.identity.domain.AuthenticationService;
import com.consultflow.shared.audit.Audited;
import com.consultflow.shared.domain.valueobject.UserId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

/**
 * REST controller for authentication endpoints.
 * <p>
 * Handles login, registration, token refresh, and logout.
 * All endpoints are publicly accessible (no authentication required).
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    /**
     * Authenticates a user and returns access and refresh tokens.
     * <p>
     * The refresh token is returned as an HttpOnly, Secure, SameSite=Strict cookie
     * to prevent XSS attacks. The access token is returned in the response body.
     *
     * @param request the login credentials
     * @param httpServletRequest for IP address and user agent
     * @return login response with access token and user info
     */
    @PostMapping("/login")
    @Audited(action = "LOGIN", resourceType = "USER", includeRequest = true, includeResponse = false)
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                                HttpServletRequest httpServletRequest) {
        LoginResponse response = authenticationService.login(request);

        // Set refresh token as HttpOnly cookie
        ResponseCookie refreshCookie = ResponseCookie.from("refreshToken", response.refreshToken())
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/api/v1/auth")
            .maxAge(Duration.ofDays(7))
            .build();

        // Return response without refresh token in body (it's in the cookie)
        LoginResponse bodyResponse = new LoginResponse(
            response.accessToken(),
            "", // Don't return refresh token in body
            response.expiresIn(),
            response.tokenType(),
            response.userId(),
            response.email(),
            response.fullName(),
            response.tenantId(),
            response.tenantName(),
            response.roles(),
            response.permissions(),
            response.isPlatformAdmin()
        );

        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
            .body(bodyResponse);
    }

    /**
     * Registers a new user and organization.
     *
     * @param request the registration details
     * @return the created user ID
     */
    @PostMapping("/register")
    @Audited(action = "REGISTER", resourceType = "USER", includeRequest = true, includeResponse = true)
    public ResponseEntity<UserId> register(@Valid @RequestBody RegisterRequest request) {
        UserId userId = authenticationService.register(request);
        return ResponseEntity.status(201).body(userId);
    }

    /**
     * Refreshes the access token using the refresh token from cookie.
     *
     * @param request optional refresh token in body (falls back to cookie)
     * @param httpServletRequest for cookie extraction
     * @return new login response with rotated tokens
     */
    @PostMapping("/refresh")
    @Audited(action = "TOKEN_REFRESH", resourceType = "USER", includeRequest = false, includeResponse = false)
    public ResponseEntity<LoginResponse> refreshToken(@RequestBody(required = false) RefreshTokenRequest request,
                                                       HttpServletRequest httpServletRequest) {
        String refreshToken = extractRefreshToken(request, httpServletRequest);

        RefreshTokenRequest tokenRequest = new RefreshTokenRequest(refreshToken);
        LoginResponse response = authenticationService.refreshToken(tokenRequest);

        // Set new refresh token as HttpOnly cookie (rotation)
        ResponseCookie refreshCookie = ResponseCookie.from("refreshToken", response.refreshToken())
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/api/v1/auth")
            .maxAge(Duration.ofDays(7))
            .build();

        LoginResponse bodyResponse = new LoginResponse(
            response.accessToken(),
            "",
            response.expiresIn(),
            response.tokenType(),
            response.userId(),
            response.email(),
            response.fullName(),
            response.tenantId(),
            response.tenantName(),
            response.roles(),
            response.permissions(),
            response.isPlatformAdmin()
        );

        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
            .body(bodyResponse);
    }

    /**
     * Logs out the current user by revoking their refresh token.
     *
     * @param httpServletRequest for cookie extraction
     * @return no content
     */
    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    @Audited(action = "LOGOUT", resourceType = "USER", includeRequest = false, includeResponse = false)
    public ResponseEntity<Void> logout(HttpServletRequest httpServletRequest) {
        // The actual logout is handled by the authentication service
        // which extracts the user from the security context
        authenticationService.logout(null, null); // Service extracts from context

        // Clear the refresh token cookie
        ResponseCookie clearCookie = ResponseCookie.from("refreshToken", "")
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/api/v1/auth")
            .maxAge(0)
            .build();

        return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
            .build();
    }

    /**
     * Gets the current authenticated user's information.
     *
     * @return current user info
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Audited(action = "READ", resourceType = "USER", includeRequest = false, includeResponse = true)
    public ResponseEntity<LoginResponse> getCurrentUser(HttpServletRequest httpServletRequest) {
        String authHeader = httpServletRequest.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String accessToken = authHeader.substring(7);
            var principal = authenticationService.validateAccessToken(accessToken);

            LoginResponse response = new LoginResponse(
                accessToken,
                "",
                900, // 15 minutes in seconds
                "Bearer",
                principal.userId(),
                principal.getUsername(), // email
                principal.getUsername(), // full name - would need to be fetched from user service
                principal.tenantId(),
                "", // tenant name
                principal.roles(),
                principal.permissions(),
                principal.isPlatformAdmin()
            );

            return ResponseEntity.ok(response);
        }
        return ResponseEntity.status(401).build();
    }

    private String extractRefreshToken(RefreshTokenRequest request, HttpServletRequest httpServletRequest) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            return request.refreshToken();
        }

        // Extract from cookie
        if (httpServletRequest.getCookies() != null) {
            for (var cookie : httpServletRequest.getCookies()) {
                if ("refreshToken".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        throw new com.consultflow.shared.domain.exception.UnauthorizedAccessException("Refresh token not found");
    }
}