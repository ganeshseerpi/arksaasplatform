package com.ark.api.report;

import com.ark.domain.common.PageRequestBO;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.annotation.QueryValue;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;

/** Query parameters of {@code GET /v1/reports/investor-balances}. */
@Introspected
public record InvestorBalancesRequest(
        @Parameter(description = "Include transactions dated on or before this date. Default: today (UTC)")
        @QueryValue @Nullable LocalDate asOf,
        @Parameter(description = "Only this investor")
        @QueryValue @Nullable Long investorId,
        @Parameter(description = "Only this fund")
        @QueryValue @Nullable Long fundId,
        @Parameter(description = "Also return positions that net to 0")
        @QueryValue(defaultValue = "false") boolean includeZero,
        @Parameter(description = "Zero-based page number")
        @QueryValue(defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size, 1 to 100")
        @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
}
