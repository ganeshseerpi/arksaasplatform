package com.ark.api.fundtransaction;

import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

/**
 * Body of create and update (full replacement): every field required. {@code amount} is a decimal
 * string, e.g. "250000.00", greater than 0. {@code direction} is not accepted: it comes from the type.
 */
@Serdeable
public record FundTransactionRequest(
        @NotNull Long fundId,
        @NotNull Long investorId,
        @NotNull TransactionType transactionType,
        @Schema(example = "2026-12-01", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull LocalDate transactionDate,
        @Schema(description = "Decimal string greater than 0, at most 2 decimals", example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull @Pattern(regexp = "^\\d{1,15}(\\.\\d{1,2})?$",
                message = "must be a decimal string with up to 15 digits and 2 decimals, e.g. \"250000.00\"") String amount,
        @Schema(description = "Must equal the fund base currency", example = "USD", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO 4217 code, e.g. USD") String currency) {
}
