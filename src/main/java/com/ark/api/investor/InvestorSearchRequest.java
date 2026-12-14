package com.ark.api.investor;

import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.annotation.QueryValue;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.Instant;
import java.util.List;

/**
 * Query parameters of {@code GET /v1/investors}. Time ranges: {@code *From} inclusive, {@code *To} exclusive.
 * {@code sort}: {@code createdTime|updatedTime[,asc|desc]}; default {@code createdTime,desc}.
 */
@Introspected
public record InvestorSearchRequest(
        @Parameter(description = "Only these ids; repeat the parameter for several (?id=1&id=2)", explode = Explode.TRUE)
        @QueryValue("id") @Nullable List<Long> id,
        @Parameter(description = "Only investors with this status")
        @QueryValue @Nullable Status status,
        @Parameter(description = "Created at or after this instant (inclusive), ISO-8601, e.g. 2026-12-01T00:00:00Z")
        @QueryValue @Nullable Instant createdFrom,
        @Parameter(description = "Created before this instant (exclusive)")
        @QueryValue @Nullable Instant createdTo,
        @Parameter(description = "Updated at or after this instant (inclusive)")
        @QueryValue @Nullable Instant updatedFrom,
        @Parameter(description = "Updated before this instant (exclusive)")
        @QueryValue @Nullable Instant updatedTo,
        @Parameter(description = "Sort field and direction: createdTime|updatedTime[,asc|desc]. Default createdTime,desc; ties broken by id")
        @QueryValue @Nullable String sort,
        @Parameter(description = "Zero-based page number")
        @QueryValue(defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size, 1 to 100")
        @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
}
