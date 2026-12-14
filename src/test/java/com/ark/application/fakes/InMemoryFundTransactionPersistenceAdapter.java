package com.ark.application.fakes;

import com.ark.adapter.persistence.fundtransaction.FundTransactionPersistenceAdapter;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.FundTransactionFilterBO;
import com.ark.domain.fundtransaction.FundTransactionSortField;

import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/** Fake transaction store for service unit tests. Keeps soft-deleted rows, like the real table. */
public class InMemoryFundTransactionPersistenceAdapter implements FundTransactionPersistenceAdapter {

    private final Map<Long, FundTransactionBO> rows = new LinkedHashMap<>();
    private final Set<Long> deleted = new HashSet<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public FundTransactionBO save(FundTransactionBO t) {
        Instant now = Instant.now();
        FundTransactionBO saved = new FundTransactionBO(t.id() == null ? ids.incrementAndGet() : t.id(), t.fundId(),
                t.investorId(), t.transactionType(), t.direction(), t.transactionDate(), t.amount(), t.currency(),
                t.id() == null ? now : t.createdTime(), now);
        rows.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<FundTransactionBO> findById(Long id) {
        return deleted.contains(id) ? Optional.empty() : Optional.ofNullable(rows.get(id));
    }

    @Override
    public boolean existsLiveByFundId(Long fundId) {
        return rows.values().stream().anyMatch(t -> t.fundId().equals(fundId) && !deleted.contains(t.id()));
    }

    @Override
    public boolean existsAnyByFundId(Long fundId) {
        return rows.values().stream().anyMatch(t -> t.fundId().equals(fundId));
    }

    @Override
    public boolean existsLiveByInvestorId(Long investorId) {
        return rows.values().stream().anyMatch(t -> t.investorId().equals(investorId) && !deleted.contains(t.id()));
    }

    @Override
    public PageBO<FundTransactionBO> search(FundTransactionFilterBO filter, SortBO<FundTransactionSortField> sort,
                                            PageRequestBO page) {
        throw new UnsupportedOperationException("covered by FundTransactionControllerTest");
    }

    @Override
    public boolean softDelete(Long id) {
        return rows.containsKey(id) && deleted.add(id);
    }
}
