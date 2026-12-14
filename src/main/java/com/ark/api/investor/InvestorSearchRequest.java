package com.ark.api.investor;

import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.annotation.QueryValue;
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
        @QueryValue("id") @Nullable List<Long> id,
        @QueryValue @Nullable Status status,
        @QueryValue @Nullable Instant createdFrom,
        @QueryValue @Nullable Instant createdTo,
        @QueryValue @Nullable Instant updatedFrom,
        @QueryValue @Nullable Instant updatedTo,
        @QueryValue @Nullable String sort,
        @QueryValue(defaultValue = "0") @Min(0) int page,
        @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
}
