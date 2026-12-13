package com.ark.adapter.persistence.tenant;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.tenant.DuplicateTenantException;
import com.ark.domain.tenant.TenantBO;

import java.util.Optional;

/**
 * Database access for tenants. Takes and returns business objects only, so callers never see
 * entities, repositories or SQL.
 */
public interface TenantPersistenceAdapter {

    /**
     * Inserts the tenant if it has no id, otherwise updates it.
     *
     * @throws DuplicateTenantException if another tenant already has this name
     */
    TenantBO save(TenantBO tenant);

    Optional<TenantBO> findById(Long id);

    boolean existsById(Long id);

    boolean existsByName(String name);

    /** True if a tenant other than {@code excludedId} has this name. */
    boolean existsByNameExcludingId(String name, Long excludedId);

    /**
     * Tenants sorted by name. If {@code nameContains} is null or blank, returns all tenants;
     * otherwise only those whose name contains it, ignoring case.
     */
    PageBO<TenantBO> search(String nameContains, PageRequestBO pageRequest);

    void deleteById(Long id);
}
