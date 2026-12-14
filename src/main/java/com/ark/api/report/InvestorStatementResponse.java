package com.ark.api.report;

import com.ark.api.common.PageResponse;
import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * An investor's activity in one fund. Opening, totals and closing cover the whole period; {@code lines}
 * is one page of it, ordered by transaction date then id.
 */
@Serdeable
public record InvestorStatementResponse(
        Long investorId,
        String investorName,
        Long fundId,
        String fundName,
        String currency,
        LocalDate dateFrom,
        LocalDate dateTo,
        @Schema(description = "Net of all earlier transactions", example = "500000.00",
                requiredMode = Schema.RequiredMode.REQUIRED) String openingBalance,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String totalCredits,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String totalDebits,
        @Schema(description = "openingBalance + totalCredits - totalDebits", example = "748749.50",
                requiredMode = Schema.RequiredMode.REQUIRED) String closingBalance,
        PageResponse<StatementLineResponse> lines) {
}
