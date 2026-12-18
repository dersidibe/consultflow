package com.consultflow.organization.infrastructure.persistence;

import com.consultflow.organization.domain.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for organization entities.
 * <p>
 * Organizations are tenants themselves, so they don't have tenant isolation
 * in the traditional sense. Platform admins can access all organizations.
 */
public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

    /**
     * Finds an organization by name.
     *
     * @param name the organization name
     * @return the organization if found
     */
    Optional<Organization> findByName(String name);

    /**
     * Checks if an organization with the given name exists.
     *
     * @param name the organization name
     * @return true if exists
     */
    boolean existsByName(String name);

    /**
     * Finds an organization by name (alias for platform admin access).
     *
     * @param name the organization name
     * @return the organization if found
     */
    @Query("SELECT o FROM Organization o WHERE o.name = :name")
    Optional<Organization> findByNameIgnoreTenant(@Param("name") String name);
}