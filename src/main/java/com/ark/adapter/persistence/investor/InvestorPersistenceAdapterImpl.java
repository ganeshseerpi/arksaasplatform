package com.ark.adapter.persistence.investor;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.investor.DuplicateInvestorException;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorFilterBO;
import com.ark.domain.investor.InvestorSortField;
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
class InvestorPersistenceAdapterImpl implements InvestorPersistenceAdapter {

    private final InvestorJdbcRepository repository;

    InvestorPersistenceAdapterImpl(InvestorJdbcRepository repository) {
        this.repository = repository;
    }

    @Override
    public InvestorBO save(InvestorBO investor) {
        InvestorEntity entity = InvestorEntityMapper.toEntity(investor);
        try {
            return InvestorEntityMapper.toBO(entity.id() == null ? repository.save(entity) : repository.update(entity));
        } catch (DataAccessException e) {
            if (isUniqueViolation(e)) {
                throw new DuplicateInvestorException(investor.email());
            }
            throw e;
        }
    }

    @Override
    public Optional<InvestorBO> findById(Long id) {
        return repository.findById(id).map(InvestorEntityMapper::toBO);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmail(email);
    }

    @Override
    public boolean existsByEmailExcludingId(String email, Long excludedId) {
        return repository.existsByEmailAndIdNotEqual(email, excludedId);
    }

    @Override
    public PageBO<InvestorBO> search(InvestorFilterBO filter, SortBO<InvestorSortField> sort, PageRequestBO page) {
        PredicateSpecification<InvestorEntity> spec = PredicateSpecification.<InvestorEntity>where(in("id", filter.ids()))
                .and(equalTo("status", filter.status()))
                .and(inRange("createdTime", filter.created(), false))
                .and(inRange("updatedTime", filter.updated(), false));
        String sortProperty = switch (sort.field()) {
            case CREATED_TIME -> "createdTime";
            case UPDATED_TIME -> "updatedTime";
        };
        return toPageBO(repository.findAll(spec, pageable(page, sortProperty, sort.direction())),
                page, InvestorEntityMapper::toBO);
    }

    @Override
    public boolean softDelete(Long id) {
        return repository.softDelete(id) > 0;
    }
}
