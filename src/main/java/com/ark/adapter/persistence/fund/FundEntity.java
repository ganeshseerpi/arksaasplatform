package com.ark.adapter.persistence.fund;

import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.DateCreated;
import io.micronaut.data.annotation.DateUpdated;
import io.micronaut.data.annotation.GeneratedValue;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.Where;

import java.time.Instant;

/**
 * Row of the {@code fund} table. {@code @Where} hides soft-deleted rows from every generated query;
 * {@code deleted_time} itself is only written by {@link FundJdbcRepository#softDelete}.
 */
@MappedEntity("fund")
@Where("@.deleted_time IS NULL")
record FundEntity(
        @Id @GeneratedValue @Nullable Long id,
        String name,
        String baseCurrency,
        Status status,
        @DateCreated @Nullable Instant createdTime,
        @DateUpdated @Nullable Instant updatedTime) {
}
