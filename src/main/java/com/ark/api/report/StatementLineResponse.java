package com.ark.api.report;

import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/** One transaction on a statement, with the investor's balance in the fund after it. */
@Serdeable
public record StatementLineResponse(
        Long transactionId,
        LocalDate transactionDate,
        TransactionType transactionType,
        Direction direction,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String amount,
        @Schema(example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String runningBalance) {
}
