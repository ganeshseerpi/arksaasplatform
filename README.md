# arksaasplatform

Micronaut 5 service backed by an in-memory H2 database.

## Prerequisites

- **JDK 25**

No database to install: H2 runs inside the app.

Gradle comes with the repo through `./gradlew`, so you don't need to install it.

## Quick start

```bash
./gradlew run
```

This starts the app on <http://localhost:8080> using the `dev` environment. H2 creates the database in
memory, Flyway applies the migrations in `src/main/resources/db/migration`, then loads the
[sample data](#sample-data). The data lives only as long as the app: every restart begins again from the
sample data.

Try it:

```bash
curl "localhost:8080/v1/funds"
curl "localhost:8080/v1/fund-transactions?fundId=1&direction=CREDIT&sort=transactionDate,desc"
curl "localhost:8080/v1/reports/investor-balances?asOf=2026-12-31"
curl "localhost:8080/v1/investors/1/statement?fundId=1&dateFrom=2026-06-01&dateTo=2026-12-31"
curl -i -X POST localhost:8080/v1/fund-transactions -H 'Content-Type: application/json' \
  -d '{"fundId":1,"investorId":1,"transactionType":"CONTRIBUTION","transactionDate":"2026-12-10","amount":"25000.00","currency":"USD"}'
curl localhost:8080/health
```

### Sample data

In the `dev` environment (`./gradlew run`), Flyway also runs
[`db/seed/R__sample_data.sql`](src/main/resources/db/seed/R__sample_data.sql) after the migrations. Tests
and other environments don't load it. On a fresh database the ids are:

| Funds | Investors |
|-------|-----------|
| 1 Growth Fund I (USD) | 1 Jane Doe |
| 2 Income Fund II (EUR) | 2 John Smith |
| 3 Legacy Fund (GBP, INACTIVE) | 3 Acme Pension Trust (no email) |
| 4 Opportunity Fund III (USD, no transactions: deletable) | 4 Old Investor (INACTIVE) |
| 5 Closed Fund (soft-deleted: 404) | 5 Pending Investor (no transactions: deletable) |

18 transactions (June 2025 to December 2026) cover every type and both currencies; a 19th
(id 9) is soft-deleted. Balances as of 2026-12-31:

| Fund | Jane Doe | John Smith | Acme Pension Trust | Old Investor |
|------|---------:|-----------:|-------------------:|-------------:|
| Growth Fund I (USD) | 231875.00 | 149500.00 | 496749.50 | |
| Income Fund II (EUR) | 74625.00 | | 289500.00 | |
| Legacy Fund (GBP) | | 10000.00 | | 0.00 |

Handy cases: a duplicate name (`POST /v1/funds` with `Growth Fund I`) → 409; a transaction for fund 3 or
investor 4 → 409 (INACTIVE); a EUR transaction for fund 1 → 400; `DELETE /v1/funds/1` → 409 (has
transactions); `DELETE /v1/funds/4` → 204. `SampleDataTest` checks these numbers, so update both together.

## API

**OpenAPI:** the spec is generated from the code at compile time.

- Swagger UI: <http://localhost:8080/swagger-ui/index.html> (while the app runs)
- Spec: <http://localhost:8080/swagger/openapi.yml>, with a committed copy in [`docs/openapi.yml`](docs/openapi.yml)
- After changing the API, run `./gradlew updateOpenApiSpec` and commit `docs/openapi.yml`
  (`OpenApiSpecTest` fails while it's out of date).

**Postman:** import [`postman/arksaasplatform.postman_collection.json`](postman/arksaasplatform.postman_collection.json)
(File → Import). It has 52 requests in folders (setup, funds, investors, fund transactions, reports,
deletes), covering every endpoint and its error codes, each with tests. Run the whole collection with the
Collection Runner, in order: requests save the ids they create for later ones, names and emails get a
unique `runId`, and the last folder deletes what it created (soft delete, so the rows stay in the
database). Change the `baseUrl` collection variable to target another host.

Every resource has the same five endpoints:

| Endpoint | Success | Errors |
|----------|---------|--------|
| `POST /v1/{resource}` | **201** + `Location: /v1/{resource}/{id}` | 400 invalid body, 404 referenced fund/investor, 409 conflict |
| `GET /v1/{resource}?filters&sort&page&size` | **200**, one page | 400 bad filter, sort or paging |
| `GET /v1/{resource}/{id}` | **200** | 404 (missing or deleted) |
| `PUT /v1/{resource}/{id}` | **200** (full replacement) | 400, 404, 409 |
| `DELETE /v1/{resource}/{id}` | **204** (soft delete) | 404, 409 still has transactions |
| `GET /health` | **200** `UP` (503 if the database is down) | |

| Resource | Body fields | List filters | Sort fields |
|----------|-------------|--------------|-------------|
| `funds` | `name` (unique), `baseCurrency` (ISO 4217), `status` | `id`*, `status`, `createdFrom/To`, `updatedFrom/To` | `createdTime`, `updatedTime` |
| `investors` | `name`, `email` (optional, unique), `status` | same as funds | `createdTime`, `updatedTime` |
| `fund-transactions` | `fundId`, `investorId`, `transactionType`, `transactionDate`, `amount`, `currency` | `id`*, `fundId`, `investorId`, `transactionType`*, `direction`, `currency`, `amountMin/Max`, `dateFrom/To`, `createdFrom/To`, `updatedFrom/To` | `transactionDate`, `createdTime`, `updatedTime` |

\* repeatable, e.g. `?id=1&id=2`.

Rules worth knowing:

- **Transaction types** and their direction: `CONTRIBUTION`, `INTEREST_INCOME` are `CREDIT`;
  `DISTRIBUTION`, `GENERAL_EXPENSE`, `MANAGEMENT_FEE` are `DEBIT`. The server sets `direction`; clients
  don't send it.
- A transaction's `currency` must equal its fund's `baseCurrency` (400). The fund and investor must exist
  (404) and be `ACTIVE` (409). A fund's currency can't change once it has transactions (409).
- **Amounts** are JSON strings (`"250000.00"`, > 0, up to 2 decimals) and come back with 2 decimals.
- **Soft delete**: `DELETE` hides the row (404 afterwards) but keeps it in the table. Funds and investors
  with live transactions can't be deleted (409). Deleted names/emails can be reused.
- **Status** `ACTIVE`/`INACTIVE` is a business state, separate from deletion. Default `ACTIVE`.
- **Ranges**: timestamp `From` inclusive / `To` exclusive (ISO-8601, e.g. `2026-12-01T00:00:00Z`);
  `dateFrom/dateTo` and `amountMin/amountMax` inclusive. From after to → 400.
- **Sorting**: `sort=<field>[,asc|desc]`; default `createdTime` desc; ties broken by `id`.
- **Paging**: `page` zero-based; `size` 1 to 100 (default 20). Response:
  `{ "items": [...], "page", "size", "totalItems", "totalPages" }`.
- Errors use [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807) `application/problem+json`, for example:

  ```json
  { "type": "about:blank", "status": 409, "title": "Conflict", "detail": "Fund 'Growth Fund I' already exists" }
  ```

### Reports

Read-only, computed in SQL from transaction dates. Deleted rows never count; INACTIVE funds and investors
do. Net and balance mean credits minus debits, always per fund (one currency). Dates and months are
inclusive at both ends.

| Endpoint | Returns | Errors |
|----------|---------|--------|
| `GET /v1/reports/fund-activity?dateFrom&dateTo[&fundId*][&status][&page&size]` | Page of funds (by name), each with totals per transaction type, credits, debits, `netFlow`, `transactionCount`; funds without activity show zeros | 400 |
| `GET /v1/reports/investor-balances[?asOf][&investorId][&fundId][&includeZero][&page&size]` | Page of investor × fund balances as of `asOf` (default today, UTC), with `lastActivityDate`; zero balances hidden unless `includeZero=true` | 400 |
| `GET /v1/funds/{fundId}/monthly-flows?from=YYYY-MM&to=YYYY-MM` | `openingCumulative`, then every month (empty ones as zeros) with credits, debits, `netFlow`, `cumulativeNet` since the fund's first transaction; at most 120 months | 400, 404 |
| `GET /v1/investors/{investorId}/statement?fundId&dateFrom&dateTo[&page&size]` | `openingBalance`, totals, `closingBalance`, and `lines` (a page of transactions by date, then id, each with `runningBalance`) | 400, 404 |

```bash
curl "localhost:8080/v1/reports/fund-activity?dateFrom=2026-01-01&dateTo=2026-12-31"
curl "localhost:8080/v1/investors/1/statement?fundId=1&dateFrom=2026-12-01&dateTo=2026-12-31"
```

## Code structure

Packages are organised by **layer first, then feature** (`fund`, `investor`, `fundtransaction`, `report`):

```
com.ark
├── api/                          HTTP layer
│   ├── common/                   PageResponse, SortApiMapper, MoneyApiMapper
│   ├── error/                    domain exception → problem+json (400, 404, 409)
│   └── fund/                     FundController, Create/UpdateFundRequest, FundSearchRequest,
│                                 FundResponse, FundApiMapper
├── application/                  use cases and business rules
│   └── fund/                     FundService (interface), FundServiceImpl
├── domain/                       business objects (BO suffix), enums, exceptions; plain Java
│   ├── common/                   PageBO, PageRequestBO, SortBO, RangeBO, Status, base exceptions
│   └── fund/                     FundBO, FundFilterBO, FundSortField, FundNotFoundException, ...
└── adapter/                      database access only
    └── persistence/
        ├── common/               CriteriaSpecifications, SqlErrors
        └── fund/                 FundPersistenceAdapter (interface), FundPersistenceAdapterImpl,
                                  FundEntity, FundJdbcRepository, FundEntityMapper
```

(`investor` and `fundtransaction` follow the same shape in every layer. `report` is read-only: no entity
or repository; `ReportPersistenceAdapterImpl` runs aggregate SQL through `JdbcOperations`.)

How a request flows:

```
FundController ─▶ FundService ─▶ FundPersistenceAdapter ─▶ FundJdbcRepository ─▶ H2
   (api)          (interface)      (interface)               (Micronaut Data)
    request/response ⇄ BO                  BO ⇄ FundEntity
```

Rules (checked by `ArchitectureTest`, so breaking them fails the build):

- `api` → `application` → `adapter`; every layer may use `domain`.
- `api` never uses `adapter`; `adapter` never uses `application` or `api`; `domain` uses no other layer and
  no framework classes.
- Callers use interfaces only (`FundService`, `FundPersistenceAdapter`), never `*Impl` classes.
- Entities and repositories stay inside the adapter; services only see BOs.

Each layer has its own object types: `*Request`/`*Response` in `api`, `*BO` in `domain`, `*Entity` in
`adapter`. Mappers convert between them at the layer boundary.

**Adding a new feature**: follow `fund` (or `fundtransaction` if it references other entities) in each
layer, plus a Flyway migration. The full conventions are in [`CLAUDE.md`](CLAUDE.md). With Claude Code, run
`/new-entity Project name:string description:text?` to scaffold one end to end.

## Database

| Setting  | Value                                   |
|----------|-----------------------------------------|
| Engine   | H2, in memory, inside the app's JVM     |
| JDBC URL | `jdbc:h2:mem:arksaas;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1` |
| User     | `sa` (no password)                      |

`DB_CLOSE_DELAY=-1` keeps the database alive while the app runs; it is gone when the app stops.

## Configuration

| File | Purpose |
|------|---------|
| `src/main/resources/application.properties` | Datasource (H2 URL, credentials, dialect, driver), Flyway |
| `src/main/resources/application-dev.properties` | Sample data (`db/seed`) and `/health` details (local only) |
| `openapi.properties` | OpenAPI generation (read at compile time): Swagger UI, spec file name |

`./gradlew run` sets `MICRONAUT_ENVIRONMENTS=dev` (see `build.gradle`). To keep the data between runs,
point H2 at a file instead with environment variables:

```bash
DB_URL='jdbc:h2:file:./data/arksaas;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH' ./gradlew run
```

**Running from IntelliJ:** add the environment variable
`MICRONAUT_ENVIRONMENTS=dev` to the `Application` run configuration.

## Database migrations

Add new Flyway scripts to `src/main/resources/db/migration`, named
`V<n>__<description>.sql` (for example `V4__create_project.sql`). They run
automatically on startup. Never edit a migration after it has been applied to a database that keeps
its data (a file database or a deployed one).

When a migration changes a table, update the sample data in `src/main/resources/db/seed` to match.
It's a repeatable migration (`R__`): Flyway re-runs it whenever it changes, and every insert is guarded
by `NOT EXISTS` so re-running it adds nothing twice.

## Tests

```bash
./gradlew test
```

| Test | What it covers |
|------|----------------|
| `*ServiceImplTest` | business rules, against in-memory fake adapters |
| `*ControllerTest` | every endpoint, status code, filter and sort against the H2 database |
| `SchemaConstraintsTest` | the database's own constraints, with plain SQL |
| `OpenApiSpecTest` | spec and Swagger UI are served; `docs/openapi.yml` is up to date |
| `SampleDataTest` | the `dev` sample data loads and gives the documented balances |
| `ArchitectureTest` | the layer and naming rules above |

Tests run against their own in-memory H2 database; nothing needs to be running.

## Troubleshooting

- **Port 8080 already in use:** find the process with `lsof -i :8080` and stop it.
- **Flyway checksum mismatch after editing a migration:** only possible with a file database
  (`DB_URL=jdbc:h2:file:…`); delete its files (e.g. `./data/arksaas.mv.db`) and start again.
- **`docs/openapi.yml is stale` after an incremental build:** regenerate from a clean build:
  `./gradlew clean updateOpenApiSpec`.

## References

- [Micronaut User Guide](https://docs.micronaut.io/5.2.10/guide/index.html)
- [Micronaut Data JDBC](https://micronaut-projects.github.io/micronaut-data/latest/guide/index.html#jdbc)
- [Micronaut Flyway](https://micronaut-projects.github.io/micronaut-flyway/latest/guide/index.html)
- [H2 Database](https://h2database.com/html/main.html)
