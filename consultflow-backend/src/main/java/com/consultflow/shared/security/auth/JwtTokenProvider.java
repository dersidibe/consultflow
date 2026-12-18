package com.consultflow.shared.security.auth;

import com.consultflow.shared.domain.valueobject.OrganizationId;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * JWT token provider for creating and validating access and refresh tokens.
 * <p>
 * Uses HS256 algorithm with a configured secret key. In production, consider
 * using RS256 with asymmetric keys for better security.
 */
@Component
public class JwtTokenProvider {

    @Value("${consultflow.jwt.secret}")
    private String secret;

    @Value("${consultflow.jwt.access-token-expiry:900000}")
    private long accessTokenExpiryMs;

    @Value("${consultflow.jwt.refresh-token-expiry:604800000}")
    private long refreshTokenExpiryMs;

    @Value("${consultflow.jwt.issuer:consultflow}")
    private String issuer;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Creates a new access token for the given user.
     *
     * @param userId          the user ID
     * @param tenantId        the tenant ID
     * @param organizationId  the organization ID
     * @param roles           the user's roles
     * @param permissions     the user's permissions
     * @param isPlatformAdmin whether the user is a platform admin
     * @return the signed JWT access token
     */
    public String createAccessToken(UserId userId, TenantId tenantId, OrganizationId organizationId,
                                    List<String> roles, List<String> permissions, boolean isPlatformAdmin) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(accessTokenExpiryMs);

        return Jwts.builder()
            .issuer(issuer)
            .subject(userId.toString())
            .claim("tid", tenantId.toString())
            .claim("org", organizationId.toString())
            .claim("roles", roles)
            .claim("permissions", permissions)
            .claim("isPlatformAdmin", isPlatformAdmin)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(secretKey)
            .compact();
    }

    /**
     * Creates a new refresh token for the given user.
     *
     * @param userId   the user ID
     * @param familyId the token family ID for rotation tracking
     * @return the signed JWT refresh token
     */
    public String createRefreshToken(UserId userId, UUID familyId) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(refreshTokenExpiryMs);

        return Jwts.builder()
            .issuer(issuer)
            .subject(userId.toString())
            .claim("type", "refresh")
            .claim("familyId", familyId.toString())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(secretKey)
            .compact();
    }

    /**
     * Validates an access token and returns its claims.
     *
     * @param token the JWT token to validate
     * @return the token claims
     * @throws io.jsonwebtoken.JwtException if the token is invalid or expired
     */
    public Claims validateAccessToken(String token) {
        return Jwts.parser()
            .verifyWith(secretKey)
            .requireIssuer(issuer)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    /**
     * Validates a refresh token and returns its claims.
     *
     * @param token the JWT token to validate
     * @return the token claims
     * @throws io.jsonwebtoken.JwtException if the token is invalid or expired
     */
    public Claims validateRefreshToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(secretKey)
            .requireIssuer(issuer)
            .build()
            .parseSignedClaims(token)
            .getPayload();

        if (!"refresh".equals(claims.get("type", String.class))) {
            throw new IllegalArgumentException("Token is not a refresh token");
        }
        return claims;
    }

    /**
     * Extracts the user ID from a token without full validation.
     * Used for logging and debugging.
     *
     * @param token the JWT token
     * @return the user ID if present
     */
    public UserId extractUserId(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
        return UserId.fromString(claims.getSubject());
    }

    public long getAccessTokenExpiryMs() {
        return accessTokenExpiryMs;
    }

    public long getRefreshTokenExpiryMs() {
        return refreshTokenExpiryMs;
    }
}