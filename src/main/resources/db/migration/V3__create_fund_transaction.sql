-- An investor's transaction applied to a fund. Amounts are always positive; direction says
-- whether it is a CREDIT or DEBIT and must match the transaction type.
CREATE TABLE fund_transaction (
    id               BIGSERIAL     PRIMARY KEY,
    fund_id          BIGINT        NOT NULL,
    investor_id      BIGINT        NOT NULL REFERENCES investor (id) ON DELETE RESTRICT,
    transaction_type VARCHAR(32)   NOT NULL CHECK (transaction_type IN
                       ('CONTRIBUTION', 'INTEREST_INCOME', 'DISTRIBUTION', 'GENERAL_EXPENSE', 'MANAGEMENT_FEE')),
    direction        VARCHAR(8)    NOT NULL CHECK (direction IN ('CREDIT', 'DEBIT')),
    transaction_date DATE          NOT NULL,
    amount           NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    currency         CHAR(3)       NOT NULL,
    created_time     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_time     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_time     TIMESTAMPTZ,
    -- One FK gives "fund exists" and "currency = fund's base currency", and blocks changing a fund's
    -- currency once it has transactions.
    CONSTRAINT fund_transaction_fund_currency_fk FOREIGN KEY (fund_id, currency)
        REFERENCES fund (id, base_currency) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fund_transaction_direction_matches_type CHECK (
        (transaction_type IN ('CONTRIBUTION', 'INTEREST_INCOME')) = (direction = 'CREDIT'))
);

CREATE INDEX fund_transaction_fund_date_idx     ON fund_transaction (fund_id, transaction_date);
CREATE INDEX fund_transaction_investor_date_idx ON fund_transaction (investor_id, transaction_date);
CREATE INDEX fund_transaction_date_id_idx       ON fund_transaction (transaction_date, id);
CREATE INDEX fund_transaction_created_time_idx  ON fund_transaction (created_time);
CREATE INDEX fund_transaction_updated_time_idx  ON fund_transaction (updated_time);
