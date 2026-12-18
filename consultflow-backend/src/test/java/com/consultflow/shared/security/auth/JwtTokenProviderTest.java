package com.consultflow.shared.security.auth;

import com.consultflow.shared.domain.valueobject.OrganizationId;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.domain.valueobject.UserId;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for JwtTokenProvider.
 * Tests token creation, validation, and claims extraction.
 */
class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private SecretKey secretKey;
    private String base64Secret;

    @BeforeEach
    void setUp() {
        // Use a 256-bit key for HS256 (32 bytes)
        base64Secret = "test-secret-key-for-testing-only-min-256-bits-test-secret-key-for-testing-only-min-256-bits";
        byte[] keyBytes = base64Secret.getBytes(StandardCharsets.UTF_8);
        secretKey = Keys.hmacShaKeyFor(keyBytes);

        jwtTokenProvider = new JwtTokenProvider();
        // Use reflection to set the secret since it's @Value
        try {
            java.lang.reflect.Field field = JwtTokenProvider.class.getDeclaredField("secret");
            field.setAccessible(true);
            field.set(jwtTokenProvider, base64Secret);

            java.lang.reflect.Field accessExpiryField = JwtTokenProvider.class.getDeclaredField("accessTokenExpiryMs");
            accessExpiryField.setAccessible(true);
            accessExpiryField.set(jwtTokenProvider, 900000L); // 15 minutes

            java.lang.reflect.Field refreshExpiryField = JwtTokenProvider.class.getDeclaredField("refreshTokenExpiryMs");
            refreshExpiryField.setAccessible(true);
            refreshExpiryField.set(jwtTokenProvider, 604800000L); // 7 days

            java.lang.reflect.Field issuerField = JwtTokenProvider.class.getDeclaredField("issuer");
            issuerField.setAccessible(true);
            issuerField.set(jwtTokenProvider, "consultflow");

            // Call @PostConstruct
            java.lang.reflect.Method postConstruct = JwtTokenProvider.class.getDeclaredMethod("init");
            postConstruct.setAccessible(true);
            postConstruct.invoke(jwtTokenProvider);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize JwtTokenProvider", e);
        }
    }

    @Test
    void shouldCreateValidAccessToken() {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        String accessToken = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);

        assertThat(accessToken).isNotNull();
        assertThat(accessToken).isNotBlank();
    }

    @Test
    void shouldCreateValidRefreshToken() {
        UserId userId = UserId.generate();
        UUID familyId = UUID.randomUUID();

        String refreshToken = jwtTokenProvider.createRefreshToken(userId, familyId);

        assertThat(refreshToken).isNotNull();
        assertThat(refreshToken).isNotBlank();
    }

    @Test
    void shouldValidateValidAccessToken() {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        String accessToken = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);

        Claims claims = jwtTokenProvider.validateAccessToken(accessToken);

        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
    }

    @Test
    void shouldRejectInvalidToken() {
        String invalidToken = "invalid.token.string";

        assertThatThrownBy(() -> jwtTokenProvider.validateAccessToken(invalidToken))
            .isInstanceOf(io.jsonwebtoken.JwtException.class);
    }

    @Test
    void shouldRejectExpiredToken() {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        // Create token with very short expiry
        String expiredToken = createExpiredToken(userId, tenantId, orgId, roles, permissions);

        assertThatThrownBy(() -> jwtTokenProvider.validateAccessToken(expiredToken))
            .isInstanceOf(io.jsonwebtoken.ExpiredJwtException.class);
    }

    @Test
    void shouldValidateValidRefreshToken() {
        UserId userId = UserId.generate();
        UUID familyId = UUID.randomUUID();

        String refreshToken = jwtTokenProvider.createRefreshToken(userId, familyId);

        Claims claims = jwtTokenProvider.validateRefreshToken(refreshToken);

        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.get("type", String.class)).isEqualTo("refresh");
        assertThat(claims.get("familyId", String.class)).isEqualTo(familyId.toString());
    }

    @Test
    void shouldRejectNonRefreshTokenAsRefreshToken() {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        String accessToken = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);

        assertThatThrownBy(() -> jwtTokenProvider.validateRefreshToken(accessToken))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("not a refresh token");
    }

    @Test
    void shouldExtractUserIdFromToken() {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        String accessToken = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);

        UserId extractedUserId = jwtTokenProvider.extractUserId(accessToken);

        assertThat(extractedUserId).isEqualTo(userId);
    }

    @Test
    void shouldCreateValidTokensForSameInput() {
        UserId userId = UserId.generate();
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        OrganizationId orgId = OrganizationId.of(UUID.randomUUID());
        List<String> roles = List.of("ROLE_USER");
        List<String> permissions = List.of("READ_PROJECTS");

        String token1 = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);
        String token2 = jwtTokenProvider.createAccessToken(userId, tenantId, orgId, roles, permissions, false);

        // Both tokens should be valid
        assertThat(jwtTokenProvider.validateAccessToken(token1)).isNotNull();
        assertThat(jwtTokenProvider.validateAccessToken(token2)).isNotNull();

        // Both tokens should contain the same claims
        Claims claims1 = jwtTokenProvider.validateAccessToken(token1);
        Claims claims2 = jwtTokenProvider.validateAccessToken(token2);
        assertThat(claims1.getSubject()).isEqualTo(claims2.getSubject());
        assertThat(claims1.get("tid", String.class)).isEqualTo(claims2.get("tid", String.class));
        assertThat(claims1.get("org", String.class)).isEqualTo(claims2.get("org", String.class));
    }

    @Test
    void shouldReturnCorrectExpiryValues() {
        assertThat(jwtTokenProvider.getAccessTokenExpiryMs()).isEqualTo(900000L);
        assertThat(jwtTokenProvider.getRefreshTokenExpiryMs()).isEqualTo(604800000L);
    }

    private String createExpiredToken(UserId userId, TenantId tenantId, OrganizationId orgId,
                                       List<String> roles, List<String> permissions) {
        Instant now = Instant.now();
        Instant expiry = now.minusSeconds(60); // Expired 1 minute ago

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
}