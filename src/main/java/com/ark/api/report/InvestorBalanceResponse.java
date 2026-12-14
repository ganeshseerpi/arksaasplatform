package com.ark.api.report;

import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/** An investor's net position (credits - debits) in one fund, in the fund's currency. */
@Serdeable
public record InvestorBalanceResponse(
        Long investorId,
        String investorName,
        Long fundId,
        String fundName,
        String currency,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String balance,
        LocalDate lastActivityDate) {
}
