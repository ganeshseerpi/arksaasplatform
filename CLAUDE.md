# arksaasplatform — project rules

Micronaut 5 + Java 25 + H2 in memory (Micronaut Data JDBC, Flyway). To add an entity end to end, use the
`/new-entity` skill.

**Patterns to copy:** `fund` for a standalone entity (CRUD, soft delete, status, filters, date sorting);
`fundtransaction` for an entity that references others (FKs, cross-entity rules).

## Commands
- Run locally: `./gradlew run` (`dev` environment; in-memory H2, reloaded with the sample data on every start)
- Tests: `./gradlew test` (each run gets its own in-memory H2; nothing else needs to be running)
- Refresh the OpenAPI copy: `./gradlew clean updateOpenApiSpec` (an incremental build can drop Javadoc
  descriptions and make `OpenApiSpecTest` fail)

## Package layout: layer first, then feature
```
com.ark.api.<feature>                   <X>Controller, Create<X>Request, Update<X>Request, <X>SearchRequest,
                                        <X>Response, <X>ApiMapper
com.ark.api.common                      PageResponse, SortApiMapper
com.ark.api.error                       NotFound/Conflict/InvalidInput exception handlers, ProblemResponses
com.ark.application.<feature>           <X>Service (interface), <X>ServiceImpl
com.ark.domain.<feature>                <X>BO, <X>FilterBO, <X>SortField (enum), other enums,
                                        <X>NotFoundException, Duplicate<X>Exception
com.ark.domain.common                   PageBO, PageRequestBO, SortBO, RangeBO, SortDirection, Status,
                                        NotFoundException, ConflictException, InvalidInputException
com.ark.adapter.persistence.<feature>   <X>PersistenceAdapter (interface), <X>PersistenceAdapterImpl,
                                        <X>Entity, <X>JdbcRepository, <X>EntityMapper
com.ark.adapter.persistence.common      CriteriaSpecifications, SqlErrors (adapters only)
```

## Layer rules (enforced by `ArchitectureTest`; never weaken it to make code pass)
- Calls go `api → application → adapter`. Every layer may use `domain`. Nothing calls `api`.
- `api` never touches `adapter`. `adapter` never touches `application` or `api`.
- Callers depend on **interfaces** (`<X>Service`, `<X>PersistenceAdapter`), never on `*Impl`. A service may
  use other features' persistence adapters (e.g. `FundServiceImpl` asks the transaction adapter).
- `domain` is plain Java: no `io.micronaut.*` or `jakarta.*` imports.
- The persistence adapter takes and returns **BOs only**. `<X>Entity`, `<X>JdbcRepository` and
  `<X>EntityMapper` are **package-private** and never leave `adapter.persistence.<feature>`.
- Business rules (uniqueness, existence, status, cross-entity checks) live in `<X>ServiceImpl`.
- Transactions: `@Transactional` on service methods (`readOnly = true` for reads). Not on controllers.

## Objects and naming
- One type per layer: `*Request`/`*Response` (api, `@Serdeable` records) ⇄ `*BO` (domain records)
  ⇄ `*Entity` (adapter, `@MappedEntity` record). Hand-written static mappers at each boundary.
- Domain records end in `BO`. Domain **enums** (`Status`, `TransactionType`, `<X>SortField`) and
  exceptions don't. API requests may use domain enums directly.
- Request records carry Jakarta validation (`@NotBlank`, `@Size(max = …)` matching the column, `@Pattern`).
- Don't expose entities or BOs in HTTP responses; don't accept BOs in request bodies.
- Values the server derives (e.g. `direction` from `transactionType`) are never accepted from clients.

## HTTP conventions
New endpoints live under **`/v1`** (`@Controller("/v1/<plural-kebab>")`).

| Operation | Success | Errors |
|---|---|---|
| `POST /v1/<plural>` | 201 + `Location: /v1/<plural>/{id}` (`HttpResponse.created(body, uri)`) | 400, 404 (referenced entity), 409 |
| `GET /v1/<plural>?filters&sort&page&size` | 200 `PageResponse<…>` | 400 |
| `GET /v1/<plural>/{id}` | 200 | 404 (missing or soft-deleted) |
| `PUT /v1/<plural>/{id}` | 200 (full replacement, no PATCH) | 400, 404, 409 |
| `DELETE /v1/<plural>/{id}` | 204 soft delete (`@Status(NO_CONTENT)`) | 404, 409 (still referenced) |

- Controllers: `@ExecuteOn(TaskExecutors.BLOCKING)` (JDBC is blocking), `@Body @Valid`, return mapped responses.
- **OpenAPI** (micronaut-openapi, generated at compile time): `@Tag` on the controller (declare new tags in
  `Application`'s `@OpenAPIDefinition`); on every endpoint `@Operation(operationId, summary, description)` and
  one `@ApiResponse` per status code in the table above — success with its body schema (201 also the
  `Location` header), errors with `application/problem+json` and `ProblemResponse`. Search request fields get
  `@Parameter(description)`, repeatable ones `explode = Explode.TRUE`. Request/response fields that need it
  get `@Schema(example, description)`; add `requiredMode = REQUIRED` whenever a non-null field has `@Schema`
  (it overrides the inferred required list). Then `./gradlew updateOpenApiSpec` and commit `docs/openapi.yml`.
- **Errors** are `application/problem+json`. Services throw subclasses of the shared domain exceptions:
  `NotFoundException` → 404, `ConflictException` → 409, `InvalidInputException` → 400 (rules validation
  annotations can't express). One handler per base class in `api/error`; no per-entity handlers. Messages
  are shown to clients: write them for clients, never include internals.
- **Lists**: always paginated — `page` zero-based (default 0), `size` 1–`PageRequestBO.MAX_SIZE` (default 20).
  Query parameters are a `<X>SearchRequest` record (`@Introspected`, `@QueryValue` fields) bound with
  `@Valid @RequestBean`. Repeatable params use `List<…>` (`?id=1&id=2`). Collections in responses carry
  `@JsonInclude(ALWAYS)`: Micronaut Serde otherwise omits empty ones (`PageResponse.items` does).
- **Filters**: ranges are `<field>From`/`<field>To` (timestamps: from inclusive, to exclusive) or
  `<field>Min`/`<field>Max` and dates (inclusive). Build them with `RangeBO.of(name, from, to)` (from > to → 400).
- **Sorting**: `sort=<field>[,asc|desc]` on date fields only, parsed by `SortApiMapper` against the
  resource's allowed-field map; unknown field/direction → 400. **Default: `createdTime` desc.** The adapter
  always adds `id` in the same direction as a tie-breaker.
- **Money**: amounts are JSON **strings** (`"250000.00"`, formatted by `MoneyApiMapper`), validated with `@Pattern`, `BigDecimal` inside,
  accepted and returned with the column's scale: `NUMERIC(19,2)`, so at most 2 decimals in, always 2 out
  (`"250000.50"`). Never accept more decimals than the column stores (no silent rounding).

## Reports (read-only aggregates; see `report`)
- Cross-entity reports: `GET /v1/reports/<name>`; reports about one fund/investor:
  `GET /v1/<plural>/{id}/<name>`. All in `ReportController`, tag `Reports`.
- Dates are transaction dates, inclusive at both ends. Net/balance = credits − debits, per fund (never
  summed across currencies). Deleted rows never count; INACTIVE ones do.
- Fixed ordering (by name, then id; statement lines by date, then id): no `sort` parameter and no
  created/updated filters, unlike resource lists. Paginated with `PageResponse` when unbounded; bounded
  ones (monthly flows, max 120 months) are not.
- Aggregation, paging and running balances happen in SQL (`ReportPersistenceAdapterImpl`, plain SQL via
  `JdbcOperations`, values always bound as parameters). The service checks referenced rows (404) and does
  only light arithmetic (zero-filling months, closing balance). Multi-query reports use
  `@Transactional(readOnly = true, isolation = REPEATABLE_READ)` so all parts come from one snapshot.

## Database
- Database is **H2** (native mode, `Dialect.H2`, URL in `application.properties`). Write standard SQL that H2
  accepts: `CAST(x AS type)` (no `::`), `CURRENT_TIMESTAMP`, `GROUP BY <expression>` (not `GROUP BY 1`), and
  don't use reserved words such as `month`, `year`, `value` as aliases.
- Every table: `id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY`, `created_time`, `updated_time`
  `TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP` (entity: `@DateCreated` / `@DateUpdated`;
  no other code sets them) and `deleted_time TIMESTAMP WITH TIME ZONE` (soft delete).
- **Soft delete**: entity has `@Where("@.deleted_time IS NULL")`, so every generated query skips deleted rows.
  `deleted_time` is not an entity field; the repository has
  `@Query("UPDATE <table> SET deleted_time = CURRENT_TIMESTAMP, updated_time = CURRENT_TIMESTAMP WHERE id = :id AND deleted_time IS NULL") long softDelete(Long id)`.
  `@Query` methods are **not** filtered by `@Where`: add `deleted_time IS NULL` yourself if needed.
  Never physically delete; FKs are `ON DELETE RESTRICT` as a guard.
- Business state (`ACTIVE`/`INACTIVE`) is a separate `status` column, not deletion.
- Enums are `VARCHAR + CHECK` (not a database `ENUM` type); Java enums map by name.
- Column names are snake_case; Java fields camelCase (Micronaut maps them automatically).
- Queries: derived query methods for fixed lookups (`existsByName…`). **Multi-filter search** uses criteria:
  repository extends `JpaSpecificationExecutor`, adapter chains `CriteriaSpecifications` helpers (each
  adds nothing when its filter is unset). Filtering and sorting always happen in SQL.
- Text "contains" search: `findBy<Field>Ilike` with `%…%`, escaping `\`, `%`, `_` in the adapter.
- "Unique among live rows" rules (fund name, investor email) are enforced **only in the service** (→ 409):
  H2 has no partial indexes, so there is no DB index for them and two concurrent requests can both pass.
  A plain unique constraint (all rows) is mapped from SQLState `23505` (`SqlErrors.isUniqueViolation`).
- Prefer DB constraints that make invalid data impossible (CHECKs, composite FKs) as a safety net behind
  the service checks.
- Index foreign keys and every filtered or sortable column with useful selectivity; skip low-cardinality
  columns (status, type, currency).

## Migrations (Flyway, `src/main/resources/db/migration`)
- Name `V<n>__<description>.sql`, next number in sequence; one table per migration.
- **Never edit a migration that has been applied to any shared or deployed database**; add a new one.
  (The in-memory database is rebuilt on every start, so before anything is deployed, merging into an
  earlier script is OK.)
- **Sample data**: `src/main/resources/db/seed/R__sample_data.sql`, a repeatable migration loaded only in
  `dev` (`flyway.datasources.default.locations` in `application-dev.properties`). Look rows up by name, never
  hard-code ids, and guard every insert with `NOT EXISTS`. Keep it valid when the schema changes and keep
  the numbers in its header, the README "Sample data" section and `SampleDataTest` in sync.

## Tests (required for every feature)
- `application/<feature>/<X>ServiceImplTest`: plain JUnit against in-memory fakes in
  `application/fakes` (no Micronaut, no database). Cover every business rule. Fakes may throw
  `UnsupportedOperationException` for `search` (pure delegation; covered by the API test).
- `api/<feature>/<X>ControllerTest extends ApiTestSupport`: `@MicronautTest(transactional = false)`, real
  H2 database. Cover every status code above, `Location`, problem+json bodies, soft delete (404 but row kept),
  every filter, every sort field and the default sort. Add new tables to `ApiTestSupport.cleanTables`
  (children first).
- `api/SchemaConstraintsTest`: add a case for each new DB constraint, using plain SQL.
- `api/OpenApiSpecTest` fails if `docs/openapi.yml` differs from the generated spec: run `./gradlew updateOpenApiSpec`.
- Compare timestamps at millisecond precision (H2 stores microseconds).

## Docs
Keep `README.md` in sync: API table and code-structure section when endpoints or packages change; keep
`docs/openapi.yml` current (`./gradlew updateOpenApiSpec`).
