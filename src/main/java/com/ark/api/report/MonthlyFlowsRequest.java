package com.ark.api.report;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.http.annotation.QueryValue;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Query parameters of {@code GET /v1/funds/{fundId}/monthly-flows}: an inclusive range of months. */
@Introspected
public record MonthlyFlowsRequest(
        @Parameter(description = "First month (inclusive), YYYY-MM", required = true, example = "2026-01")
        @QueryValue @NotNull @Pattern(regexp = MONTH, message = MONTH_MESSAGE) String from,
        @Parameter(description = "Last month (inclusive), YYYY-MM; at most 120 months after from", required = true, example = "2026-12")
        @QueryValue @NotNull @Pattern(regexp = MONTH, message = MONTH_MESSAGE) String to) {

    static final String MONTH = "^\\d{4}-(0[1-9]|1[0-2])$";
    static final String MONTH_MESSAGE = "must be a month as YYYY-MM, e.g. 2026-01";
}
