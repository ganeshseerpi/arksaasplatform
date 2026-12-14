package com.ark.adapter.persistence.fund;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.PageableRepository;
import io.micronaut.data.repository.jpa.JpaSpecificationExecutor;

/** Live (non-deleted) funds only, through {@code FundEntity}'s {@code @Where}. */
@JdbcRepository(dialect = Dialect.H2)
interface FundJdbcRepository extends PageableRepository<FundEntity, Long>, JpaSpecificationExecutor<FundEntity> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNotEqual(String name, Long id);

    /** @return 1 if a live fund was soft-deleted, 0 if none matched */
    @Query("UPDATE fund SET deleted_time = CURRENT_TIMESTAMP, updated_time = CURRENT_TIMESTAMP WHERE id = :id AND deleted_time IS NULL")
    long softDelete(Long id);
}
