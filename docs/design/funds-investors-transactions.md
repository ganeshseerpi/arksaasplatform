# Design: funds, investors, fund transactions

Status: **implemented** (migrations V2–V4, `/v1/funds`, `/v1/investors`, `/v1/fund-transactions`).
This is the approved design; the code is the source of truth if they ever differ. Mentions of the
`tenant` POC are historical: it was removed later (`V5__drop_tenant.sql`).

## Context
The service needs its first real entities: **funds**, **investors**, and **transactions** where an
investor applies an amount to a fund on a date. Each needs CRUD and the filters listed by the user.
They are independent of the `tenant` POC (no FK to it). This plan covers only the database schema
(tables, types, constraints, indexes, migrations), the delete/status rules the schema implies, and how
the filters map onto it.

Decisions confirmed with the user:
- Fund stores `name` + `base_currency`; investor stores `name` + optional `email`.
- A transaction's currency **must equal its fund's base currency**.
- Amounts are **always positive**; credit/debit is stored in a separate **`direction`** column.
- **Soft delete everywhere** (`deleted_time`), no hard deletes. Funds and investors also get a
  business **`status`** (ACTIVE / INACTIVE), separate from deletion.
- A fund/investor with non-deleted transactions can't be deleted (409). New transactions need an
  ACTIVE, non-deleted fund and investor.
- No user ownership yet (no users table / auth): funds and investors are global.
- Transaction filters also include `dateFrom/dateTo` on `transaction_date`.

## Conventions applied (from CLAUDE.md)
`id BIGSERIAL PK`, `created_time`/`updated_time TIMESTAMPTZ NOT NULL DEFAULT now()` on every table;
snake_case columns; new migrations only (V1 = tenant POC stays as is).

## Common columns for soft delete and status
| Column | Tables | Type | Meaning |
|---|---|---|---|
| deleted_time | all three | TIMESTAMPTZ NULL | NULL = live. `DELETE` endpoint sets it to now(); row stays in the table. |
| status | fund, investor | VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', CHECK IN ('ACTIVE','INACTIVE') | Business state, editable via PUT, filterable. |

Soft-delete behaviour (API level):
- Deleted rows are invisible: `GET /{id}` → 404, excluded from lists, can't be updated, `DELETE` again → 404.
- Unique rules (fund name, investor email) apply **only among non-deleted rows**, so a name/email can be
  reused after deletion (partial unique indexes).
- FKs keep `ON DELETE RESTRICT` as a guard against any physical delete.

## Tables

### `fund`
| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| name | VARCHAR(255) | NOT NULL; unique among non-deleted funds |
| base_currency | CHAR(3) | NOT NULL, CHECK `base_currency ~ '^[A-Z]{3}$'` (ISO 4217 code) |
| status | VARCHAR(16) | NOT NULL DEFAULT 'ACTIVE', CHECK ACTIVE/INACTIVE |
| created_time, updated_time | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| deleted_time | TIMESTAMPTZ | NULL |

Extra: `UNIQUE (id, base_currency)`, the target of the composite FK below (lets the DB enforce the
currency rule).

### `investor`
| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| name | VARCHAR(255) | NOT NULL (not unique: two investors can share a name) |
| email | VARCHAR(320) | NULL; unique among non-deleted investors when present (case-sensitive) |
| status | VARCHAR(16) | NOT NULL DEFAULT 'ACTIVE', CHECK ACTIVE/INACTIVE |
| created_time, updated_time | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| deleted_time | TIMESTAMPTZ | NULL |

### `fund_transaction`
Named `fund_transaction`, not `transaction` (SQL keyword; also avoids confusion with DB transactions /
`@Transactional`). Java names: `FundTransactionEntity`, `FundTransactionBO`, `/fund-transactions`.

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| fund_id | BIGINT | NOT NULL (FK below) |
| investor_id | BIGINT | NOT NULL, FK → `investor(id)` ON DELETE RESTRICT |
| transaction_type | VARCHAR(32) | NOT NULL, CHECK in the 5 types |
| direction | VARCHAR(8) | NOT NULL, CHECK IN ('CREDIT','DEBIT'), must match the type (CHECK below) |
| transaction_date | DATE | NOT NULL (business date the investor executed it) |
| amount | NUMERIC(19,4) | NOT NULL, CHECK `amount > 0` |
| currency | CHAR(3) | NOT NULL |
| created_time, updated_time | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| deleted_time | TIMESTAMPTZ | NULL |

- **FK `(fund_id, currency) → fund(id, base_currency)` ON DELETE RESTRICT ON UPDATE RESTRICT.** One FK
  gives both "fund exists" and "currency = fund's currency". It also blocks changing a fund's
  `base_currency` once it has transactions (including soft-deleted ones, which keeps history consistent).
  The service checks first so clients get clear 400/404/409 messages; the DB constraint is the safety net.

### Transaction type and direction
| transaction_type | direction |
|---|---|
| CONTRIBUTION | CREDIT |
| INTEREST_INCOME | CREDIT |
| DISTRIBUTION | DEBIT |
| GENERAL_EXPENSE | DEBIT |
| MANAGEMENT_FEE | DEBIT |

- Spelling fixed: the request said `DISTRUBUTION`; plan uses **`DISTRIBUTION`**.
- Both stored as `VARCHAR + CHECK`, not Postgres `ENUM`: maps straight to Java enums (`TransactionType`,
  `Direction`) and is easy to extend in a migration.
- `direction` is **set by the service from the type** (`TransactionType.direction()`); clients don't send
  it. A table CHECK makes a mismatched pair impossible:
  `(transaction_type IN ('CONTRIBUTION','INTEREST_INCOME')) = (direction = 'CREDIT')`.
  (Not a Postgres generated column: Micronaut Data would try to insert it.)

## Delete and status rules (enforced in services; listed here because the schema supports them)
| Action | Rule | API result |
|---|---|---|
| Delete fund / investor | Must have no non-deleted transactions | 409 otherwise |
| Create / update transaction | Fund and investor exist and aren't deleted | 404 otherwise |
| Create / update transaction | Fund and investor are ACTIVE | 409 otherwise |
| Create / update transaction | `currency` = fund's `base_currency` | 400 otherwise |
| Update fund `base_currency` | Fund has no transactions at all | 409 otherwise |
| Set fund / investor INACTIVE | Allowed; existing transactions stay; no new ones | 200 |

## Indexes
| Table | Index | Serves |
|---|---|---|
| fund | PK(id), UNIQUE(id, base_currency) | get by id, composite FK |
| fund | UNIQUE(name) WHERE deleted_time IS NULL | duplicate-name check |
| fund | `created_time`, `updated_time` | time-range filters, sorting (default sort uses `created_time`) |
| investor | PK(id) | get by id |
| investor | UNIQUE(email) WHERE deleted_time IS NULL | duplicate-email check |
| investor | `created_time`, `updated_time` | time-range filters, sorting (default sort uses `created_time`) |
| fund_transaction | `(fund_id, transaction_date)` | fund's transactions, date filter, "has transactions?" check |
| fund_transaction | `(investor_id, transaction_date)` | investor's transactions, date filter, "has transactions?" check |
| fund_transaction | `created_time`, `updated_time` | time-range filters, sorting (default sort uses `created_time`) |
| fund_transaction | `(transaction_date, id)` | `sort=transactionDate` without a fund/investor filter |

Not indexed on purpose: `status`, `transaction_type`, `direction`, `currency` (few distinct values;
Postgres won't use them), `amount` (range filter usually combined with fund/investor). Few rows will be
soft-deleted, so plain (non-partial) indexes are fine. Add more later if `EXPLAIN` shows a need.

## Filters → schema
All lists exclude soft-deleted rows, are paginated (`page`, `size`) per CLAUDE.md, and use ranges for
times/amounts/dates.

| Endpoint | Filter params | SQL (always plus `deleted_time IS NULL`) |
|---|---|---|
| `GET /funds` | `id` (repeatable), `status`, `createdFrom/To`, `updatedFrom/To` | `id IN`, `status =`, `created_time >= / <`, same for updated |
| `GET /investors` | same as funds | same |
| `GET /fund-transactions` | `id`, `fundId`, `investorId`, `createdFrom/To`, `updatedFrom/To`, `dateFrom/dateTo`, `amountMin/amountMax`, `currency`, `type` (repeatable), `direction` | `id IN`, `fund_id =`, `investor_id =`, ranges, `transaction_date >= / <=`, `amount >= / <=`, `currency =`, `transaction_type IN`, `direction =` |

`status` on funds/investors wasn't in the request but comes with the new column.

Implementation notes:
- Optional filter combinations can't be expressed as derived query names. The adapters will need
  Micronaut Data **criteria specifications** (`PredicateSpecification`), so CLAUDE.md's "prefer derived
  queries" rule gets an exception for multi-filter search.
- Soft delete in Micronaut Data: `@Where("@.deleted_time IS NULL")` on each entity so every generated
  query skips deleted rows, plus an update method that sets `deleted_time`. CLAUDE.md and the
  `/new-entity` skill get a soft-delete section (`deleted_time` column, partial unique indexes,
  `DELETE` → soft delete).

## Migrations
New files in `src/main/resources/db/migration` (V1 tenant untouched):
1. `V2__create_fund.sql`
2. `V3__create_investor.sql`
3. `V4__create_fund_transaction.sql`

```sql
-- V2
CREATE TABLE fund (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    base_currency CHAR(3)      NOT NULL CHECK (base_currency ~ '^[A-Z]{3}$'),
    status        VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_time  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_time  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_time  TIMESTAMPTZ,
    CONSTRAINT fund_id_currency_key UNIQUE (id, base_currency)
);
CREATE UNIQUE INDEX fund_name_live_key ON fund (name) WHERE deleted_time IS NULL;
CREATE INDEX fund_created_time_idx ON fund (created_time);
CREATE INDEX fund_updated_time_idx ON fund (updated_time);

-- V3
CREATE TABLE investor (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    email        VARCHAR(320),
    status       VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_time TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_time TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_time TIMESTAMPTZ
);
CREATE UNIQUE INDEX investor_email_live_key ON investor (email) WHERE deleted_time IS NULL;
CREATE INDEX investor_created_time_idx ON investor (created_time);
CREATE INDEX investor_updated_time_idx ON investor (updated_time);

-- V4
CREATE TABLE fund_transaction (
    id               BIGSERIAL     PRIMARY KEY,
    fund_id          BIGINT        NOT NULL,
    investor_id      BIGINT        NOT NULL REFERENCES investor (id) ON DELETE RESTRICT,
    transaction_type VARCHAR(32)   NOT NULL CHECK (transaction_type IN
                       ('CONTRIBUTION', 'INTEREST_INCOME', 'DISTRIBUTION', 'GENERAL_EXPENSE', 'MANAGEMENT_FEE')),
    direction        VARCHAR(8)    NOT NULL CHECK (direction IN ('CREDIT', 'DEBIT')),
    transaction_date DATE          NOT NULL,
    amount           NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    currency         CHAR(3)       NOT NULL,
    created_time     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_time     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_time     TIMESTAMPTZ,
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
```

## API design
All three resources live under **`/v1`**, follow CLAUDE.md conventions (JSON, problem+json errors,
paginated lists), and never expose `deleted_time`. The `/tenants` POC stays unversioned until it's
deleted; CLAUDE.md gets the rule "new endpoints go under `/v1`".

### Endpoints (same shape for each resource)
| Method + path | Body | Success | Errors |
|---|---|---|---|
| `POST /v1/{resource}` | Create request | 201 + `Location: /v1/{resource}/{id}` | 400, 404 (referenced fund/investor), 409 |
| `GET /v1/{resource}` | filters + `page`, `size` | 200 page | 400 |
| `GET /v1/{resource}/{id}` | — | 200 | 404 (missing or soft-deleted) |
| `PUT /v1/{resource}/{id}` | Update request (full replacement) | 200 | 400, 404, 409 |
| `DELETE /v1/{resource}/{id}` | — | 204 (soft delete) | 404, 409 |

`{resource}` = `funds`, `investors`, `fund-transactions`.

### Funds: `/v1/funds`
Create / update request:
```json
{ "name": "Growth Fund I", "baseCurrency": "USD", "status": "ACTIVE" }
```
- `name` required, 1–255 chars. `baseCurrency` required, `^[A-Z]{3}$`. `status` optional on create
  (default `ACTIVE`), required on update.

Response:
```json
{ "id": 1, "name": "Growth Fund I", "baseCurrency": "USD", "status": "ACTIVE",
  "createdTime": "2026-12-14T10:00:00Z", "updatedTime": "2026-12-14T10:00:00Z" }
```
- 409: name already used by a live fund; changing `baseCurrency` when the fund has transactions;
  deleting a fund with live transactions.
- List filters: `id` (repeatable), `status`, `createdFrom`, `createdTo`, `updatedFrom`, `updatedTo`.
  Sort fields: `createdTime`, `updatedTime` (see Sorting).

### Investors: `/v1/investors`
Create / update request:
```json
{ "name": "Jane Doe", "email": "jane@example.com", "status": "ACTIVE" }
```
- `name` required, 1–255. `email` optional, valid email, ≤ 320. `status` as for funds.

Response: `id`, `name`, `email`, `status`, `createdTime`, `updatedTime`.
- 409: email used by a live investor; deleting an investor with live transactions.
- List filters and sort fields: same as funds.

### Fund transactions: `/v1/fund-transactions`
Create / update request:
```json
{ "fundId": 1, "investorId": 7, "transactionType": "CONTRIBUTION",
  "transactionDate": "2026-12-01", "amount": "250000.00", "currency": "USD" }
```
- All fields required. `transactionType` one of the 5 types. `transactionDate` ISO date.
  `amount` > 0, max 15 integer + 4 decimal digits. `currency` `^[A-Z]{3}$`.
- `direction` is **not** accepted in requests; the server derives it from `transactionType`.
- `currency` is required (not defaulted from the fund) so a client can't silently book in the wrong
  currency; mismatch → 400.

Response:
```json
{ "id": 42, "fundId": 1, "investorId": 7, "transactionType": "CONTRIBUTION", "direction": "CREDIT",
  "transactionDate": "2026-12-01", "amount": "250000.0000", "currency": "USD",
  "createdTime": "...", "updatedTime": "..." }
```
- 404: fund or investor missing/deleted. 409: fund or investor INACTIVE. 400: currency ≠ fund currency.
- List filters: `id` (repeatable), `fundId`, `investorId`, `transactionType` (repeatable), `direction`,
  `currency`, `amountMin`, `amountMax`, `dateFrom`, `dateTo`, `createdFrom`, `createdTo`, `updatedFrom`,
  `updatedTo`. Sort fields: `transactionDate`, `createdTime`, `updatedTime`.

### Shared conventions
- **Amounts are JSON strings** (`"250000.00"`), parsed to `BigDecimal`: JSON numbers lose precision in
  JavaScript clients. Responses always show 4 decimals (matches `NUMERIC(19,4)`).
- **Ranges:** `*From` inclusive, `*To` exclusive for timestamps (ISO-8601 instants, e.g.
  `2026-12-01T00:00:00Z`); `dateFrom`/`dateTo` both inclusive (ISO dates); `amountMin`/`amountMax`
  inclusive. `from > to` → 400.
- **Repeatable params:** `?id=1&id=2`, `?transactionType=CONTRIBUTION&transactionType=DISTRIBUTION`.
- **Enums** in requests and filters are case-sensitive upper-case; unknown value → 400.
- **Pagination:** `page` (0-based, default 0), `size` (1–100, default 20); response is `PageResponse`
  (`items`, `page`, `size`, `totalItems`, `totalPages`).
- **Sorting:** optional `sort=<field>,<asc|desc>`, e.g. `?sort=createdTime,desc` or
  `?sort=transactionDate,asc`. Direction defaults to `asc` if omitted. One sort field per request;
  `id` in the same direction is always added as a tie-breaker so pages are stable. Allowed fields are
  the date fields per resource (funds/investors: `createdTime`, `updatedTime`; transactions also
  `transactionDate`); anything else → 400. Every allowed field is indexed.
- **Default sort (all resources):** `createdTime` desc, then `id` desc (newest first) when `sort` is
  omitted.
- **PUT is a full replacement:** all fields required; there is no PATCH for now.

## Out of scope (call out, don't build)
Users/ownership and auth; fund ↔ investor commitments or holdings tables; balances/NAV views;
an audit history of transaction edits (soft delete keeps deleted rows, but updates still overwrite
values; consider before production); multi-currency funds / FX; restoring soft-deleted rows;
sorting by non-date fields or by several fields at once; PATCH; OpenAPI docs.

## Verification
1. `./gradlew test` (Test Resources applies V1–V4 to a fresh Postgres).
2. Local: `docker compose up -d --wait && ./gradlew run`, then `psql`: `\d fund`, `\d investor`,
   `\d fund_transaction`.
3. API: curl each endpoint under `/v1` for every status code in the tables above (201 + Location, 200,
   204, 400, 404, 409), list filters including ranges and repeatable params, `sort` on each date field in
   both directions (and 400 for an unknown sort field), and that a soft-deleted row
   returns 404 but still exists in the table.
4. Constraint checks in SQL, each must be rejected: wrong currency for the fund; `amount <= 0`; unknown
   type; `direction` not matching type; physical `DELETE` of a fund/investor with transactions; changing
   a used fund's `base_currency`; two live funds with the same name. And accepted: re-creating a fund name
   after the old one is soft-deleted.
