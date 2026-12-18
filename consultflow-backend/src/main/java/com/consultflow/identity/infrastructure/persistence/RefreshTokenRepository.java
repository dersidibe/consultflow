package com.consultflow.identity.infrastructure.persistence;

import com.consultflow.shared.infrastructure.persistence.TenantAwareRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for refresh token entities.
 * <p>
 * Provides methods for token rotation, reuse detection, and revocation.
 * Note: This repository does not extend TenantAwareRepository because
 * refresh tokens are validated by family ID, not tenant ID.
 * RLS policy on refresh_tokens table handles tenant isolation.
 */
public interface RefreshTokenRepository extends TenantAwareRepository<RefreshToken, UUID> {

    /**
     * Finds a refresh token by family ID.
     *
     * @param familyId the token family ID
     * @return the refresh token if found and not revoked
     */
    Optional<RefreshToken> findByFamilyId(UUID familyId);

    /**
     * Finds all active refresh tokens for a user.
     *
     * @param userId the user ID
     * @return list of active refresh tokens
     */
    List<RefreshToken> findByUserIdAndRevokedFalse(UUID userId);

    /**
     * Revokes a specific refresh token.
     *
     * @param tokenId the token ID
     */
    @Modifying
    @Transactional
    @Query("UPDATE RefreshToken rt SET rt.revoked = TRUE, rt.revokedAt = CURRENT_TIMESTAMP WHERE rt.id = :tokenId")
    void revokeToken(@Param("tokenId") UUID tokenId);

    /**
     * Revokes all refresh tokens in a family (used for reuse detection).
     *
     * @param familyId the token family ID
     */
    @Modifying
    @Transactional
    @Query("UPDATE RefreshToken rt SET rt.revoked = TRUE, rt.revokedAt = CURRENT_TIMESTAMP WHERE rt.familyId = :familyId")
    void revokeFamily(@Param("familyId") UUID familyId);

    /**
     * Revokes all refresh tokens for a user (used on logout).
     *
     * @param userId the user ID
     */
    @Modifying
    @Transactional
    @Query("UPDATE RefreshToken rt SET rt.revoked = TRUE, rt.revokedAt = CURRENT_TIMESTAMP WHERE rt.userId = :userId")
    void revokeAllForUser(@Param("userId") UUID userId);

    /**
     * Deletes expired refresh tokens.
     *
     * @return number of deleted tokens
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiresAt < CURRENT_TIMESTAMP")
    int deleteExpiredTokens();
}