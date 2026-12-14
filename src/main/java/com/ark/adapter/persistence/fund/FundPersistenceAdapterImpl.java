package com.ark.adapter.persistence.fund;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fund.DuplicateFundException;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundFilterBO;
import com.ark.domain.fund.FundSortField;
import io.micronaut.data.exceptions.DataAccessException;
import io.micronaut.data.repository.jpa.criteria.PredicateSpecification;
import jakarta.inject.Singleton;

import java.util.Optional;

import static com.ark.adapter.persistence.common.CriteriaSpecifications.equalTo;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.in;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.inRange;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.pageable;
import static com.ark.adapter.persistence.common.CriteriaSpecifications.toPageBO;
import static com.ark.adapter.persistence.common.SqlErrors.isUniqueViolation;

@Singleton
class FundPersistenceAdapterImpl implements FundPersistenceAdapter {

    private final FundJdbcRepository repository;

    FundPersistenceAdapterImpl(FundJdbcRepository repository) {
        this.repository = repository;
    }

    @Override
    public FundBO save(FundBO fund) {
        FundEntity entity = FundEntityMapper.toEntity(fund);
        try {
            return FundEntityMapper.toBO(entity.id() == null ? repository.save(entity) : repository.update(entity));
        } catch (DataAccessException e) {
            if (isUniqueViolation(e)) {
                throw new DuplicateFundException(fund.name());
            }
            throw e;
        }
    }

    @Override
    public Optional<FundBO> findById(Long id) {
        return repository.findById(id).map(FundEntityMapper::toBO);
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
    public PageBO<FundBO> search(FundFilterBO filter, SortBO<FundSortField> sort, PageRequestBO page) {
        PredicateSpecification<FundEntity> spec = PredicateSpecification.<FundEntity>where(in("id", filter.ids()))
                .and(equalTo("status", filter.status()))
                .and(inRange("createdTime", filter.created(), false))
                .and(inRange("updatedTime", filter.updated(), false));
        String sortProperty = switch (sort.field()) {
            case CREATED_TIME -> "createdTime";
            case UPDATED_TIME -> "updatedTime";
        };
        return toPageBO(repository.findAll(spec, pageable(page, sortProperty, sort.direction())),
                page, FundEntityMapper::toBO);
    }

    @Override
    public boolean softDelete(Long id) {
        return repository.softDelete(id) > 0;
    }
}
