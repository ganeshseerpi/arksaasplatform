package com.ark.domain.fundtransaction;

/** What a fund transaction is. Each type has a fixed {@link Direction}. */
public enum TransactionType {
    CONTRIBUTION(Direction.CREDIT),
    INTEREST_INCOME(Direction.CREDIT),
    DISTRIBUTION(Direction.DEBIT),
    GENERAL_EXPENSE(Direction.DEBIT),
    MANAGEMENT_FEE(Direction.DEBIT);

    private final Direction direction;

    TransactionType(Direction direction) {
        this.direction = direction;
    }

    public Direction direction() {
        return direction;
    }
}
