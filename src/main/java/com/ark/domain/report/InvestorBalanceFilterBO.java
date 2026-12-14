package com.ark.domain.report;

import java.time.LocalDate;

/**
 * Balances include transactions dated on or before {@code asOf}. Null {@code investorId}/{@code fundId}
 * mean "all"; {@code includeZero = false} hides positions that net to 0.
 */
public record InvestorBalanceFilterBO(LocalDate asOf, Long investorId, Long fundId, boolean includeZero) {

    public InvestorBalanceFilterBO {
        if (asOf == null) {
            throw new IllegalArgumentException("asOf is required");
        }
    }
}
