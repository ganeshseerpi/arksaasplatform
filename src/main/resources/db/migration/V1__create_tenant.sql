CREATE TABLE tenant (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(255) NOT NULL UNIQUE,
    created_time TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_time TIMESTAMPTZ  NOT NULL DEFAULT now()
);
