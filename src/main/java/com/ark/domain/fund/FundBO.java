package com.ark.domain.fund;

import com.ark.domain.common.Status;

import java.time.Instant;

/**
 * A fund. {@code id}, {@code createdTime} and {@code updatedTime} are null until it is saved.
 * {@code baseCurrency} is an ISO 4217 code; every transaction of the fund uses it.
 */
public record FundBO(Long id, String name, String baseCurrency, Status status, Instant createdTime, Instant updatedTime) {

    public static FundBO newFund(String name, String baseCurrency, Status status) {
        return new FundBO(null, name, baseCurrency, status, null, null);
    }

    public FundBO withDetails(String newName, String newBaseCurrency, Status newStatus) {
        return new FundBO(id, newName, newBaseCurrency, newStatus, createdTime, updatedTime);
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }
}
