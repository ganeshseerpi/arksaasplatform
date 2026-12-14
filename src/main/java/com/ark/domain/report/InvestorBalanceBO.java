package com.ark.domain.report;

import java.math.BigDecimal;
import java.time.LocalDate;

/** An investor's net position (credits minus debits) in one fund, in the fund's currency. */
public record InvestorBalanceBO(
        Long investorId,
        String investorName,
        Long fundId,
        String fundName,
        String currency,
        BigDecimal balance,
        LocalDate lastActivityDate) {
}
