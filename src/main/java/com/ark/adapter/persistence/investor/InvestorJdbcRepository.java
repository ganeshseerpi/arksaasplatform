package com.ark.adapter.persistence.investor;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.PageableRepository;
import io.micronaut.data.repository.jpa.JpaSpecificationExecutor;

/** Live (non-deleted) investors only, through {@code InvestorEntity}'s {@code @Where}. */
@JdbcRepository(dialect = Dialect.H2)
interface InvestorJdbcRepository extends PageableRepository<InvestorEntity, Long>, JpaSpecificationExecutor<InvestorEntity> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNotEqual(String email, Long id);

    /** @return 1 if a live investor was soft-deleted, 0 if none matched */
    @Query("UPDATE investor SET deleted_time = CURRENT_TIMESTAMP, updated_time = CURRENT_TIMESTAMP WHERE id = :id AND deleted_time IS NULL")
    long softDelete(Long id);
}
