package com.ark.application.tenant;

import com.ark.adapter.persistence.tenant.TenantPersistenceAdapter;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.tenant.DuplicateTenantException;
import com.ark.domain.tenant.TenantBO;
import com.ark.domain.tenant.TenantNotFoundException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

@Singleton
public class TenantServiceImpl implements TenantService {

    private final TenantPersistenceAdapter persistence;

    public TenantServiceImpl(TenantPersistenceAdapter persistence) {
        this.persistence = persistence;
    }

    @Override
    @Transactional
    public TenantBO create(String name) {
        String cleanName = name.strip();
        if (persistence.existsByName(cleanName)) {
            throw new DuplicateTenantException(cleanName);
        }
        return persistence.save(TenantBO.newTenant(cleanName));
    }

    @Override
    @Transactional(readOnly = true)
    public TenantBO get(Long id) {
        return persistence.findById(id).orElseThrow(() -> new TenantNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageBO<TenantBO> search(String nameContains, PageRequestBO pageRequest) {
        return persistence.search(nameContains, pageRequest);
    }

    @Override
    @Transactional
    public TenantBO rename(Long id, String newName) {
        String cleanName = newName.strip();
        TenantBO existing = get(id);
        if (persistence.existsByNameExcludingId(cleanName, id)) {
            throw new DuplicateTenantException(cleanName);
        }
        return persistence.save(existing.withName(cleanName));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!persistence.existsById(id)) {
            throw new TenantNotFoundException(id);
        }
        persistence.deleteById(id);
    }
}
