package com.consultflow.shared.infrastructure.persistence;

import com.consultflow.shared.domain.valueobject.TenantId;
import com.consultflow.shared.tenant.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.support.JpaEntityInformation;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;

/**
 * Base implementation of {@link TenantAwareRepository} that automatically
 * applies tenant filtering to all queries.
 * <p>
 * This class extends Spring Data's SimpleJpaRepository and overrides
 * query methods to include the current tenant ID from TenantContext.
 *
 * @param <T>  the entity type
 * @param <ID> the entity identifier type
 */
public class BaseJpaRepository<T, ID extends Serializable> extends SimpleJpaRepository<T, ID>
        implements TenantAwareRepository<T, ID> {

    private final EntityManager entityManager;
    private final Class<T> domainClass;

    public BaseJpaRepository(JpaEntityInformation<T, ID> entityInformation, EntityManager entityManager) {
        super(entityInformation, entityManager);
        this.entityManager = entityManager;
        this.domainClass = entityInformation.getJavaType();
    }

    public BaseJpaRepository(Class<T> domainClass, EntityManager entityManager) {
        super(domainClass, entityManager);
        this.entityManager = entityManager;
        this.domainClass = domainClass;
    }

    @Override
    public Page<T> findAllByTenantId(TenantId tenantId, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> query = cb.createQuery(domainClass);
        Root<T> root = query.from(domainClass);

        Predicate tenantPredicate = cb.equal(root.get("tenantId"), tenantId.value());
        query.where(tenantPredicate);

        TypedQuery<T> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());

        List<T> content = typedQuery.getResultList();

        // Count query
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<T> countRoot = countQuery.from(domainClass);
        countQuery.select(cb.count(countRoot)).where(cb.equal(countRoot.get("tenantId"), tenantId.value()));
        Long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public List<T> findAllByTenantId(TenantId tenantId) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> query = cb.createQuery(domainClass);
        Root<T> root = query.from(domainClass);
        query.where(cb.equal(root.get("tenantId"), tenantId.value()));
        return entityManager.createQuery(query).getResultList();
    }

    @Override
    public Optional<T> findByIdAndTenantId(ID id, TenantId tenantId) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> query = cb.createQuery(domainClass);
        Root<T> root = query.from(domainClass);
        query.where(
            cb.and(
                cb.equal(root.get("id"), id),
                cb.equal(root.get("tenantId"), tenantId.value())
            )
        );
        return entityManager.createQuery(query).getResultStream().findFirst();
    }

    @Override
    public long countByTenantId(TenantId tenantId) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<T> root = query.from(domainClass);
        query.select(cb.count(root)).where(cb.equal(root.get("tenantId"), tenantId.value()));
        return entityManager.createQuery(query).getSingleResult();
    }

    @Override
    public boolean existsByIdAndTenantId(ID id, TenantId tenantId) {
        return findByIdAndTenantId(id, tenantId).isPresent();
    }

    /**
     * Saves an entity, automatically setting the tenant ID from context
     * if the entity implements TenantAware and the tenant ID is not set.
     *
     * @param entity the entity to save
     * @return the saved entity
     */
    @Override
    public <S extends T> S save(S entity) {
        if (entity instanceof TenantAware tenantAware && tenantAware.getTenantId() == null) {
            tenantAware.setTenantId(TenantContext.getTenantId());
        }
        return super.save(entity);
    }
}