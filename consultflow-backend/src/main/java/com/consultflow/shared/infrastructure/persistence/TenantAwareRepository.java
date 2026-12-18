package com.consultflow.shared.infrastructure.persistence;

import com.consultflow.shared.domain.valueobject.TenantId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Base repository interface for all tenant-aware entities.
 * <p>
 * Automatically applies tenant isolation to all queries by including
 * the current tenant ID from {@link com.consultflow.shared.tenant.TenantContext}.
 * <p>
 * Extends JpaRepository to provide standard CRUD operations with tenant filtering.
 *
 * @param <T>  the entity type
 * @param <ID> the entity identifier type
 */
@NoRepositoryBean
public interface TenantAwareRepository<T, ID> extends JpaRepository<T, ID> {

    /**
     * Finds all entities for the current tenant with pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @param pageable pagination information
     * @return a page of entities belonging to the tenant
     */
    @Query("SELECT e FROM #{#entityName} e WHERE e.tenantId = :tenantId")
    Page<T> findAllByTenantId(@Param("tenantId") TenantId tenantId, Pageable pageable);

    /**
     * Finds all entities for the current tenant.
     *
     * @param tenantId the tenant ID to filter by
     * @return a list of entities belonging to the tenant
     */
    @Query("SELECT e FROM #{#entityName} e WHERE e.tenantId = :tenantId")
    List<T> findAllByTenantId(@Param("tenantId") TenantId tenantId);

    /**
     * Finds an entity by ID and tenant ID.
     * Ensures tenant isolation at the database level.
     *
     * @param id       the entity ID
     * @param tenantId the tenant ID
     * @return the entity if found and belongs to the tenant
     */
    @Query("SELECT e FROM #{#entityName} e WHERE e.id = :id AND e.tenantId = :tenantId")
    java.util.Optional<T> findByIdAndTenantId(@Param("id") ID id, @Param("tenantId") TenantId tenantId);

    /**
     * Counts entities for the current tenant.
     *
     * @param tenantId the tenant ID to filter by
     * @return the count of entities belonging to the tenant
     */
    @Query("SELECT COUNT(e) FROM #{#entityName} e WHERE e.tenantId = :tenantId")
    long countByTenantId(@Param("tenantId") TenantId tenantId);

    /**
     * Checks if an entity exists for the current tenant.
     *
     * @param id       the entity ID
     * @param tenantId the tenant ID
     * @return true if the entity exists and belongs to the tenant
     */
    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END FROM #{#entityName} e WHERE e.id = :id AND e.tenantId = :tenantId")
    boolean existsByIdAndTenantId(@Param("id") ID id, @Param("tenantId") TenantId tenantId);
}