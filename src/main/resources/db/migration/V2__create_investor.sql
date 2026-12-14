-- Investors. Soft-deleted rows keep their data; deleted_time IS NULL means live.
CREATE TABLE investor (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    email        VARCHAR(320),
    status       VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_time TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_time TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_time TIMESTAMPTZ
);

-- Emails are unique among live investors only (NULLs never clash).
CREATE UNIQUE INDEX investor_email_live_key ON investor (email) WHERE deleted_time IS NULL;
CREATE INDEX investor_created_time_idx ON investor (created_time);
CREATE INDEX investor_updated_time_idx ON investor (updated_time);
