package com.ark.api.report;

import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;

/** One month of a fund's flows. {@code cumulativeNet} is the net since the fund's first transaction. */
@Serdeable
public record MonthlyFlowResponse(
        @Schema(description = "YYYY-MM", example = "2026-01", requiredMode = Schema.RequiredMode.REQUIRED) String month,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String credits,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String debits,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String netFlow,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String cumulativeNet) {
}
