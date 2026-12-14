package com.ark.api.report;

import com.ark.domain.common.PageRequestBO;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.core.annotation.Introspected;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Query parameters of {@code GET /v1/investors/{investorId}/statement}. The period is inclusive. */
@Introspected
public record InvestorStatementRequest(
        @Parameter(description = "The fund (statements are per fund, so one currency)", required = true)
        @QueryValue @NotNull Long fundId,
        @Parameter(description = "First transaction date (inclusive), e.g. 2026-12-01", required = true)
        @QueryValue @NotNull LocalDate dateFrom,
        @Parameter(description = "Last transaction date (inclusive), e.g. 2026-12-31", required = true)
        @QueryValue @NotNull LocalDate dateTo,
        @Parameter(description = "Zero-based page number")
        @QueryValue(defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size, 1 to 100")
        @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
}
