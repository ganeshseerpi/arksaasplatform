package com.ark.adapter.persistence.investor;

import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.DateCreated;
import io.micronaut.data.annotation.DateUpdated;
import io.micronaut.data.annotation.GeneratedValue;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.Where;

import java.time.Instant;

/** Row of the {@code investor} table; {@code @Where} hides soft-deleted rows from generated queries. */
@MappedEntity("investor")
@Where("@.deleted_time IS NULL")
record InvestorEntity(
        @Id @GeneratedValue @Nullable Long id,
        String name,
        @Nullable String email,
        Status status,
        @DateCreated @Nullable Instant createdTime,
        @DateUpdated @Nullable Instant updatedTime) {
}
