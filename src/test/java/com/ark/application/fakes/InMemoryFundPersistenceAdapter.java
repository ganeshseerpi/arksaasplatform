package com.ark.application.fakes;

import com.ark.adapter.persistence.fund.FundPersistenceAdapter;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundFilterBO;
import com.ark.domain.fund.FundSortField;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Fake fund store for service unit tests. Deleted funds are removed (they're invisible anyway). */
public class InMemoryFundPersistenceAdapter implements FundPersistenceAdapter {

    private final Map<Long, FundBO> live = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public FundBO save(FundBO fund) {
        Instant now = Instant.now();
        FundBO saved = fund.id() == null
                ? new FundBO(ids.incrementAndGet(), fund.name(), fund.baseCurrency(), fund.status(), now, now)
                : new FundBO(fund.id(), fund.name(), fund.baseCurrency(), fund.status(), fund.createdTime(), now);
        live.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<FundBO> findById(Long id) {
        return Optional.ofNullable(live.get(id));
    }

    @Override
    public boolean existsByName(String name) {
        return live.values().stream().anyMatch(f -> f.name().equals(name));
    }

    @Override
    public boolean existsByNameExcludingId(String name, Long excludedId) {
        return live.values().stream().anyMatch(f -> f.name().equals(name) && !f.id().equals(excludedId));
    }

    /** Search is plain delegation in the service; it's covered by the API tests against Postgres. */
    @Override
    public PageBO<FundBO> search(FundFilterBO filter, SortBO<FundSortField> sort, PageRequestBO page) {
        throw new UnsupportedOperationException("covered by FundControllerTest");
    }

    @Override
    public boolean softDelete(Long id) {
        return live.remove(id) != null;
    }
}
