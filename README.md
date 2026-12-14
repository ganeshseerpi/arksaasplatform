# arksaasplatform

Micronaut 5 service backed by PostgreSQL.

## Prerequisites

- **JDK 25**
- **Docker** with Compose v2 (Docker Desktop is fine)

Gradle comes with the repo through `./gradlew`, so you don't need to install it.

## Quick start

```bash
docker compose up -d --wait && ./gradlew run
```

What this does:

1. `docker compose up -d --wait` starts PostgreSQL 17 in the background and
   waits until its healthcheck passes, so the database accepts connections
   before the app starts.
2. `./gradlew run` starts the app on <http://localhost:8080> using the `dev`
   environment. Flyway applies the migrations in
   `src/main/resources/db/migration` on startup.

Try it:

```bash
curl -i -X POST localhost:8080/v1/funds -H 'Content-Type: application/json' -d '{"name":"Growth Fund I","baseCurrency":"USD"}'
curl -i -X POST localhost:8080/v1/investors -H 'Content-Type: application/json' -d '{"name":"Jane Doe","email":"jane@example.com"}'
curl -i -X POST localhost:8080/v1/fund-transactions -H 'Content-Type: application/json' \
  -d '{"fundId":1,"investorId":1,"transactionType":"CONTRIBUTION","transactionDate":"2026-12-01","amount":"250000.00","currency":"USD"}'
curl "localhost:8080/v1/fund-transactions?fundId=1&direction=CREDIT&sort=transactionDate,desc"
curl localhost:8080/health
```

## API

Design and rationale: [`docs/design/funds-investors-transactions.md`](docs/design/funds-investors-transactions.md).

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
inclusive at both ends. Design: [`docs/design/reports.md`](docs/design/reports.md).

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
FundController ─▶ FundService ─▶ FundPersistenceAdapter ─▶ FundJdbcRepository ─▶ Postgres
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

## Local database

| Setting  | Value                                   |
|----------|-----------------------------------------|
| Host     | `localhost:5432`                        |
| Database | `arksaas`                               |
| User     | `arksaas`                               |
| Password | `arksaas`                               |
| JDBC URL | `jdbc:postgresql://localhost:5432/arksaas` |

Common commands:

```bash
docker compose ps                                     # status
docker compose logs -f postgres                       # logs
docker exec -it arksaas-postgres psql -U arksaas      # psql shell
docker compose stop                                   # stop, keep data
docker compose down                                   # remove container, keep data
docker compose down -v                                # remove container AND data
```

Data persists in the `pgdata` Docker volume across restarts.

## Configuration

| File | Purpose |
|------|---------|
| `docker-compose.yml` | Local PostgreSQL with a healthcheck |
| `src/main/resources/application.properties` | Shared settings (dialect, driver, Flyway) |
| `src/main/resources/application-dev.properties` | Local datasource URL and credentials; `/health` details |
| `openapi.properties` | OpenAPI generation (read at compile time): Swagger UI, spec file name |

`./gradlew run` sets `MICRONAUT_ENVIRONMENTS=dev` (see `build.gradle`). To point
at another database, set environment variables:

```bash
DB_URL=jdbc:postgresql://myhost:5432/mydb DB_USERNAME=me DB_PASSWORD=secret ./gradlew run
```

**Running from IntelliJ:** add the environment variable
`MICRONAUT_ENVIRONMENTS=dev` to the `Application` run configuration.

## Database migrations

Add new Flyway scripts to `src/main/resources/db/migration`, named
`V<n>__<description>.sql` (for example `V4__create_project.sql`). They run
automatically on startup. Never edit a migration after it has been applied.

## Tests

```bash
./gradlew test
```

| Test | What it covers | Needs Docker |
|------|----------------|--------------|
| `*ServiceImplTest` | business rules, against in-memory fake adapters | no |
| `*ControllerTest` | every endpoint, status code, filter and sort against a real Postgres | yes |
| `SchemaConstraintsTest` | the database's own constraints, with plain SQL | yes |
| `OpenApiSpecTest` | spec and Swagger UI are served; `docs/openapi.yml` is up to date | yes |
| `ArchitectureTest` | the layer and naming rules above | no |

Tests don't use the compose database. Micronaut Test Resources starts a
throwaway PostgreSQL container for them, so Docker must be running.

## Troubleshooting

- **Port 5432 already in use:** another Postgres is running. Find it with
  `lsof -i :5432` and stop it, or change the host port in `docker-compose.yml`
  (for example `"5433:5432"`) and set `DB_URL` to match.
- **`--wait` hangs or fails:** check `docker compose logs postgres`.
- **Flyway checksum mismatch after editing a migration:** reset the local
  database with `docker compose down -v`, then start again.

## References

- [Micronaut User Guide](https://docs.micronaut.io/5.2.10/guide/index.html)
- [Micronaut Data JDBC](https://micronaut-projects.github.io/micronaut-data/latest/guide/index.html#jdbc)
- [Micronaut Flyway](https://micronaut-projects.github.io/micronaut-flyway/latest/guide/index.html)
- [Micronaut Test Resources](https://micronaut-projects.github.io/micronaut-test-resources/latest/guide/)
