package com.ark.application.fakes;

import com.ark.adapter.persistence.investor.InvestorPersistenceAdapter;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorFilterBO;
import com.ark.domain.investor.InvestorSortField;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Fake investor store for service unit tests. */
public class InMemoryInvestorPersistenceAdapter implements InvestorPersistenceAdapter {

    private final Map<Long, InvestorBO> live = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public InvestorBO save(InvestorBO investor) {
        Instant now = Instant.now();
        InvestorBO saved = investor.id() == null
                ? new InvestorBO(ids.incrementAndGet(), investor.name(), investor.email(), investor.status(), now, now)
                : new InvestorBO(investor.id(), investor.name(), investor.email(), investor.status(), investor.createdTime(), now);
        live.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<InvestorBO> findById(Long id) {
        return Optional.ofNullable(live.get(id));
    }

    @Override
    public boolean existsByEmail(String email) {
        return live.values().stream().anyMatch(i -> Objects.equals(i.email(), email));
    }

    @Override
    public boolean existsByEmailExcludingId(String email, Long excludedId) {
        return live.values().stream().anyMatch(i -> Objects.equals(i.email(), email) && !i.id().equals(excludedId));
    }

    @Override
    public PageBO<InvestorBO> search(InvestorFilterBO filter, SortBO<InvestorSortField> sort, PageRequestBO page) {
        throw new UnsupportedOperationException("covered by InvestorControllerTest");
    }

    @Override
    public boolean softDelete(Long id) {
        return live.remove(id) != null;
    }
}
