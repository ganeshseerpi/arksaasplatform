package com.ark.adapter.persistence.tenant;

import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.PageableRepository;

/**
 * Micronaut Data repository. Queries are generated at compile time from the method names.
 * Used only by {@link TenantPersistenceAdapterImpl}.
 */
@JdbcRepository(dialect = Dialect.POSTGRES)
interface TenantJdbcRepository extends PageableRepository<TenantEntity, Long> {

    /** WHERE name ILIKE ? (+ ORDER BY / LIMIT / OFFSET from the pageable, plus a COUNT query). */
    Page<TenantEntity> findByNameIlike(String pattern, Pageable pageable);

    /** WHERE name = ? */
    boolean existsByName(String name);

    /** WHERE name = ? AND id <> ? */
    boolean existsByNameAndIdNotEqual(String name, Long id);
}
