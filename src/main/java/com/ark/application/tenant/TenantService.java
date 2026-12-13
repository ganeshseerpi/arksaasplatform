package com.ark.application.tenant;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.tenant.DuplicateTenantException;
import com.ark.domain.tenant.TenantBO;
import com.ark.domain.tenant.TenantNotFoundException;

/**
 * Tenant use cases. Callers depend on this interface; Micronaut injects {@link TenantServiceImpl}.
 */
public interface TenantService {

    /** @throws DuplicateTenantException if the name is taken */
    TenantBO create(String name);

    /** @throws TenantNotFoundException if there is no tenant with this id */
    TenantBO get(Long id);

    /** Tenants sorted by name, optionally only those whose name contains {@code nameContains} (ignoring case). */
    PageBO<TenantBO> search(String nameContains, PageRequestBO pageRequest);

    /**
     * @throws TenantNotFoundException if there is no tenant with this id
     * @throws DuplicateTenantException if another tenant has the new name
     */
    TenantBO rename(Long id, String newName);

    /** @throws TenantNotFoundException if there is no tenant with this id */
    void delete(Long id);
}
