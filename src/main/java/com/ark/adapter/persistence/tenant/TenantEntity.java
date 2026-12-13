package com.ark.adapter.persistence.tenant;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.DateCreated;
import io.micronaut.data.annotation.DateUpdated;
import io.micronaut.data.annotation.GeneratedValue;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;

import java.time.Instant;

/**
 * Row of the {@code tenant} table. Used only inside the persistence adapter.
 * Micronaut Data sets {@code createdTime} on insert and {@code updatedTime} on insert and every update.
 */
@MappedEntity("tenant")
record TenantEntity(
        @Id @GeneratedValue @Nullable Long id,
        String name,
        @DateCreated @Nullable Instant createdTime,
        @DateUpdated @Nullable Instant updatedTime) {
}
