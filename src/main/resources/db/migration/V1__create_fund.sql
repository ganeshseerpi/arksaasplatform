-- Funds. Soft-deleted rows keep their data; deleted_time IS NULL means live.
CREATE TABLE fund (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    base_currency CHAR(3)      NOT NULL CHECK (base_currency ~ '^[A-Z]{3}$'),
    status        VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_time  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_time  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_time  TIMESTAMPTZ,
    -- Target of fund_transaction's (fund_id, currency) foreign key: enforces matching currency.
    CONSTRAINT fund_id_currency_key UNIQUE (id, base_currency)
);

-- Names are unique among live funds only, so a deleted fund's name can be reused.
CREATE UNIQUE INDEX fund_name_live_key ON fund (name) WHERE deleted_time IS NULL;
CREATE INDEX fund_created_time_idx ON fund (created_time);
CREATE INDEX fund_updated_time_idx ON fund (updated_time);
