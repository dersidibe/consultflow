package com.consultflow.identity.api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for token refresh.
 */
public record RefreshTokenRequest(
    @NotBlank
    String refreshToken
) {}