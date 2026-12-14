package com.ark.adapter.persistence.fundtransaction;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.PageableRepository;
import io.micronaut.data.repository.jpa.JpaSpecificationExecutor;

/** Generated queries see live transactions only (entity {@code @Where}); the {@code @Query} methods say otherwise. */
@JdbcRepository(dialect = Dialect.H2)
interface FundTransactionJdbcRepository
        extends PageableRepository<FundTransactionEntity, Long>, JpaSpecificationExecutor<FundTransactionEntity> {

    boolean existsByFundId(Long fundId);

    boolean existsByInvestorId(Long investorId);

    /** Counts deleted transactions too. */
    @Query("SELECT COUNT(*) FROM fund_transaction WHERE fund_id = :fundId")
    long countIncludingDeletedByFundId(Long fundId);

    /** @return 1 if a live transaction was soft-deleted, 0 if none matched */
    @Query("UPDATE fund_transaction SET deleted_time = CURRENT_TIMESTAMP, updated_time = CURRENT_TIMESTAMP WHERE id = :id AND deleted_time IS NULL")
    long softDelete(Long id);
}
