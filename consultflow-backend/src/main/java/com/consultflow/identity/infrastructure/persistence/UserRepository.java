package com.consultflow.identity.infrastructure.persistence;

import com.consultflow.identity.domain.User;
import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.infrastructure.persistence.TenantAwareRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for user entities with tenant isolation.
 */
public interface UserRepository extends TenantAwareRepository<User, UUID> {

    /**
     * Finds a user by email within the current tenant.
     *
     * @param email the email address
     * @return the user if found
     */
    Optional<User> findByEmail(String email);

    /**
     * Finds a user by email across all tenants (platform admin only).
     *
     * @param email the email address
     * @return the user if found
     */
    @Query("SELECT u FROM User u WHERE u.email = :email")
    Optional<User> findByEmailIgnoreTenant(@Param("email") String email);

    /**
     * Checks if a user with the given email exists in the current tenant.
     *
     * @param email the email address
     * @return true if exists
     */
    boolean existsByEmail(String email);

    /**
     * Checks if a user with the given email exists across all tenants.
     *
     * @param email the email address
     * @return true if exists
     */
    @Query("SELECT COUNT(u) > 0 FROM User u WHERE u.email = :email")
    boolean existsByEmailIgnoreTenant(@Param("email") String email);

    /**
     * Finds users by tenant ID (platform admin only).
     *
     * @param tenantId the tenant ID
     * @return list of users
     */
    @Query("SELECT u FROM User u WHERE u.tenantId = :tenantId")
    java.util.List<User> findByTenantId(@Param("tenantId") UUID tenantId);
}