package com.ark.api.fundtransaction;

import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.serde.annotation.Serdeable;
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
        @NotNull LocalDate transactionDate,
        @NotNull @Pattern(regexp = "^\\d{1,15}(\\.\\d{1,4})?$",
                message = "must be a decimal string with up to 15 digits and 4 decimals, e.g. \"250000.00\"") String amount,
        @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO 4217 code, e.g. USD") String currency) {
}
