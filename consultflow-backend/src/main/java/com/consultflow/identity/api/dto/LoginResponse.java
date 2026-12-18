package com.consultflow.identity.api.dto;

import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;

/**
 * Response DTO for successful login.
 */
public record LoginResponse(
    String accessToken,
    String refreshToken,
    long expiresIn,
    String tokenType,
    UserId userId,
    String email,
    String fullName,
    TenantId tenantId,
    String tenantName,
    java.util.List<String> roles,
    java.util.List<String> permissions,
    boolean isPlatformAdmin
) {}