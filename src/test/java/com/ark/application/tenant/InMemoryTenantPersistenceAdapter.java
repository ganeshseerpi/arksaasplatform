package com.ark.application.tenant;

import com.ark.adapter.persistence.tenant.TenantPersistenceAdapter;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.tenant.TenantBO;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Fake database for service unit tests. */
class InMemoryTenantPersistenceAdapter implements TenantPersistenceAdapter {

    private final Map<Long, TenantBO> rows = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public TenantBO save(TenantBO tenant) {
        // Mirrors the real adapter: created time set on insert, updated time on insert and every update.
        Instant now = Instant.now();
        TenantBO saved = tenant.id() == null
                ? new TenantBO(ids.incrementAndGet(), tenant.name(), now, now)
                : new TenantBO(tenant.id(), tenant.name(), tenant.createdTime(), now);
        rows.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<TenantBO> findById(Long id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public boolean existsById(Long id) {
        return rows.containsKey(id);
    }

    @Override
    public boolean existsByName(String name) {
        return rows.values().stream().anyMatch(t -> t.name().equals(name));
    }

    @Override
    public boolean existsByNameExcludingId(String name, Long excludedId) {
        return rows.values().stream().anyMatch(t -> t.name().equals(name) && !t.id().equals(excludedId));
    }

    @Override
    public PageBO<TenantBO> search(String nameContains, PageRequestBO pageRequest) {
        List<TenantBO> matches = rows.values().stream()
                .filter(t -> nameContains == null || nameContains.isBlank()
                        || t.name().toLowerCase(Locale.ROOT).contains(nameContains.strip().toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing(TenantBO::name))
                .toList();
        List<TenantBO> page = matches.stream()
                .skip((long) pageRequest.page() * pageRequest.size())
                .limit(pageRequest.size())
                .toList();
        return new PageBO<>(page, pageRequest.page(), pageRequest.size(), matches.size());
    }

    @Override
    public void deleteById(Long id) {
        rows.remove(id);
    }
}
