package com.ark.domain.investor;

import com.ark.domain.common.Status;

import java.time.Instant;

/** An investor. {@code email} is optional. {@code id} and the times are null until saved. */
public record InvestorBO(Long id, String name, String email, Status status, Instant createdTime, Instant updatedTime) {

    public static InvestorBO newInvestor(String name, String email, Status status) {
        return new InvestorBO(null, name, email, status, null, null);
    }

    public InvestorBO withDetails(String newName, String newEmail, Status newStatus) {
        return new InvestorBO(id, newName, newEmail, newStatus, createdTime, updatedTime);
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }
}
