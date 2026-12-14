package com.ark.api.report;

import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.annotation.QueryValue;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

/** Query parameters of {@code GET /v1/reports/fund-activity}. The period is inclusive at both ends. */
@Introspected
public record FundActivityRequest(
        @Parameter(description = "First transaction date of the period (inclusive), e.g. 2026-01-01", required = true)
        @QueryValue @NotNull LocalDate dateFrom,
        @Parameter(description = "Last transaction date of the period (inclusive), e.g. 2026-12-31", required = true)
        @QueryValue @NotNull LocalDate dateTo,
        @Parameter(description = "Only these funds; repeat the parameter for several", explode = Explode.TRUE)
        @QueryValue("fundId") @Nullable List<Long> fundId,
        @Parameter(description = "Only funds with this status")
        @QueryValue @Nullable Status status,
        @Parameter(description = "Zero-based page number")
        @QueryValue(defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size, 1 to 100")
        @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
}
