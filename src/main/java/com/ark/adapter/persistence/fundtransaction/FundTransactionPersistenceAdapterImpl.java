package com.ark.adapter.persistence.fundtransaction;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.FundTransactionFilterBO;
import com.ark.domain.fundtransaction.FundTransactionSortField;
import io.micronaut.data.repository.jpa.criteria.PredicateSpecification;
import jakarta.inject.Singleton;

import java.util.Optional;

import static com.ark.adapter.persistence.common.CriteriaSpecifications.equalTo;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.in;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.inRange;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.pageable;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.toPageBO;

@Singleton
class FundTransactionPersistenceAdapterImpl implements FundTransactionPersistenceAdapter {

    private final FundTransactionJdbcRepository repository;

    FundTransactionPersistenceAdapterImpl(FundTransactionJdbcRepository repository) {
        this.repository = repository;
    }

    @Override
    public FundTransactionBO save(FundTransactionBO transaction) {
        FundTransactionEntity entity = FundTransactionEntityMapper.toEntity(transaction);
        return FundTransactionEntityMapper.toBO(entity.id() == null ? repository.save(entity) : repository.update(entity));
    }

    @Override
    public Optional<FundTransactionBO> findById(Long id) {
        return repository.findById(id).map(FundTransactionEntityMapper::toBO);
    }

    @Override
    public boolean existsLiveByFundId(Long fundId) {
        return repository.existsByFundId(fundId);
    }

    @Override
    public boolean existsAnyByFundId(Long fundId) {
        return repository.countIncludingDeletedByFundId(fundId) > 0;
    }

    @Override
    public boolean existsLiveByInvestorId(Long investorId) {
        return repository.existsByInvestorId(investorId);
    }

    @Override
    public PageBO<FundTransactionBO> search(FundTransactionFilterBO filter, SortBO<FundTransactionSortField> sort,
                                            PageRequestBO page) {
        PredicateSpecification<FundTransactionEntity> spec =
                PredicateSpecification.<FundTransactionEntity>where(in("id", filter.ids()))
                        .and(equalTo("fundId", filter.fundId()))
                        .and(equalTo("investorId", filter.investorId()))
                        .and(in("transactionType", filter.types()))
                        .and(equalTo("direction", filter.direction()))
                        .and(equalTo("currency", filter.currency()))
                        .and(inRange("amount", filter.amount(), true))
                        .and(inRange("transactionDate", filter.transactionDate(), true))
                        .and(inRange("createdTime", filter.created(), false))
                        .and(inRange("updatedTime", filter.updated(), false));
        String sortProperty = switch (sort.field()) {
            case TRANSACTION_DATE -> "transactionDate";
            case CREATED_TIME -> "createdTime";
            case UPDATED_TIME -> "updatedTime";
        };
        return toPageBO(repository.findAll(spec, pageable(page, sortProperty, sort.direction())),
                page, FundTransactionEntityMapper::toBO);
    }

    @Override
    public boolean softDelete(Long id) {
        return repository.softDelete(id) > 0;
    }
}
