package com.ark.adapter.persistence.tenant;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.tenant.DuplicateTenantException;
import com.ark.domain.tenant.TenantBO;
import io.micronaut.data.exceptions.DataAccessException;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.model.Sort;
import jakarta.inject.Singleton;

import java.sql.SQLException;
import java.util.Optional;

@Singleton
class TenantPersistenceAdapterImpl implements TenantPersistenceAdapter {

    /** Postgres error code for a unique constraint violation. */
    private static final String UNIQUE_VIOLATION = "23505";

    private final TenantJdbcRepository repository;

    TenantPersistenceAdapterImpl(TenantJdbcRepository repository) {
        this.repository = repository;
    }

    @Override
    public TenantBO save(TenantBO tenant) {
        TenantEntity entity = TenantEntityMapper.toEntity(tenant);
        try {
            TenantEntity saved = entity.id() == null ? repository.save(entity) : repository.update(entity);
            return TenantEntityMapper.toBO(saved);
        } catch (DataAccessException e) {
            // The service checks for duplicates first; this catches two requests racing for the same name.
            if (isUniqueViolation(e)) {
                throw new DuplicateTenantException(tenant.name());
            }
            throw e;
        }
    }

    @Override
    public Optional<TenantBO> findById(Long id) {
        return repository.findById(id).map(TenantEntityMapper::toBO);
    }

    @Override
    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    @Override
    public boolean existsByName(String name) {
        return repository.existsByName(name);
    }

    @Override
    public boolean existsByNameExcludingId(String name, Long excludedId) {
        return repository.existsByNameAndIdNotEqual(name, excludedId);
    }

    @Override
    public PageBO<TenantBO> search(String nameContains, PageRequestBO pageRequest) {
        Pageable pageable = Pageable.from(pageRequest.page(), pageRequest.size(), Sort.of(Sort.Order.asc("name")));
        Page<TenantEntity> page = (nameContains == null || nameContains.isBlank())
                ? repository.findAll(pageable)
                : repository.findByNameIlike("%" + escapeLike(nameContains.strip()) + "%", pageable);
        return new PageBO<>(
                page.getContent().stream().map(TenantEntityMapper::toBO).toList(),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalSize());
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }

    /** Treat % and _ in user input as literal characters, not LIKE wildcards. */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static boolean isUniqueViolation(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
