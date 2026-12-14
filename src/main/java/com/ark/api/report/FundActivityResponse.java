package com.ark.api.report;

import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;

/** One fund's totals for the period, as decimal strings in the fund's currency. */
@Serdeable
public record FundActivityResponse(
        Long fundId,
        String fundName,
        String currency,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String contributions,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String interestIncome,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String distributions,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String generalExpenses,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String managementFees,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String totalCredits,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String totalDebits,
        @Schema(description = "totalCredits - totalDebits", example = "196400.00", requiredMode = Schema.RequiredMode.REQUIRED) String netFlow,
        long transactionCount) {
}
