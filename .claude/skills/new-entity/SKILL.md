---
name: new-entity
description: Add a new entity end to end (migration, persistence adapter, BO, service, REST controller under /v1, tests, README) following this project's conventions. Use when the user asks to add a new entity, resource, table or CRUD endpoints.
argument-hint: "<EntityName> <field:type> ... (e.g. Project name:string description:text?)"
---

# Add a new entity

Arguments: `$ARGUMENTS`: entity name, then fields as `name:type`, with `?` for optional
(e.g. `Project name:string description:text?`). If fields, uniqueness or relationships are not clear,
ask before writing code.

Follow `CLAUDE.md`. Templates: **`fund`** for a standalone entity, **`fundtransaction`** for one with
foreign keys and cross-entity rules. Open the template's file in each layer and mirror it. Don't invent
new patterns.

## 0. Confirm the design first
State back to the user, in a short table, before writing files:
- Entity name `X`, Java package `<feature>` (lower-case, no separators), table (snake_case singular),
  URL `/v1/<plural-kebab>`
- Fields: Java type, column type, nullable, max length, unique among live rows?
- Whether it has `status` (ACTIVE/INACTIVE) like fund/investor
- Relationships: FK columns, which entity, rules (referenced row must exist / be ACTIVE → 404 / 409),
  whether deleting the referenced entity is blocked while live rows point to it (→ 409)
- List filters (ids, FKs, enums, ranges) and sortable date fields (default sort is `createdTime` desc)

Type mapping: `string` → `String`/`VARCHAR(255)`, `text` → `String`/`TEXT`, `long` → `Long`/`BIGINT`,
`int` → `Integer`/`INTEGER`, `bool` → `Boolean`/`BOOLEAN`, `money` → `BigDecimal`/`NUMERIC(19,2)` (JSON
string in the API), `date` → `LocalDate`/`DATE`, `instant` → `Instant`/`TIMESTAMPTZ`, `uuid` → `UUID`,
`enum(A|B)` → Java enum in `domain.<feature>` / `VARCHAR(32) CHECK (... IN (...))`.

## 1. Migration
`V<next>__create_<table>.sql` (never edit existing ones). Always: `id BIGSERIAL PRIMARY KEY`,
`created_time`/`updated_time TIMESTAMPTZ NOT NULL DEFAULT now()`, `deleted_time TIMESTAMPTZ`.
Enums and status as `VARCHAR + CHECK`. Unique-among-live as `CREATE UNIQUE INDEX ... WHERE deleted_time IS NULL`.
FKs `ON DELETE RESTRICT`. Indexes on FKs (with the main date column if useful), `created_time`,
`updated_time` and every other sortable date. See `V1__create_fund.sql` / `V3__create_fund_transaction.sql`.

## 2. Domain (`com.ark.domain.<feature>`), plain Java only
Mirror `domain/fund/` (and `domain/fundtransaction/` for enums with behaviour):
- `XBO` record with `newX(...)` factory and `withDetails(...)`; `XFilterBO` (sets + `RangeBO`s, normalised
  in the compact constructor); `XSortField` enum; any enums.
- `XNotFoundException extends NotFoundException`; `DuplicateXException extends ConflictException` if unique.
  Other conflicts/invalid input: throw `ConflictException` / `InvalidInputException` with a client-facing message.

## 3. Persistence adapter (`com.ark.adapter.persistence.<feature>`)
Mirror `adapter/persistence/fund/`:
- `XEntity`: package-private `@MappedEntity("<table>")` + `@Where("@.deleted_time IS NULL")` record,
  `@DateCreated`/`@DateUpdated`, no `deletedTime` field.
- `XJdbcRepository`: package-private, `PageableRepository` + `JpaSpecificationExecutor`; derived `existsBy…`
  methods; `softDelete` `@Query` (see CLAUDE.md).
- `XEntityMapper` (package-private), `XPersistenceAdapter` (public interface, BOs only),
  `XPersistenceAdapterImpl` (package-private `@Singleton`): search chains `CriteriaSpecifications`
  (`in`, `equalTo`, `inRange(..., toInclusive)`), sort via `pageable(...)`; map `SqlErrors.isUniqueViolation`
  to the duplicate exception.
- If other entities must not be deleted while this one references them, add `existsLiveBy<Parent>Id` and
  call it from the parent's service `delete` (see `FundTransactionPersistenceAdapter`, `FundServiceImpl`).

## 4. Application (`com.ark.application.<feature>`)
`XService` interface (javadoc lists the exceptions per method) and `XServiceImpl` (`@Singleton`,
`@Transactional`, `readOnly = true` on reads). Check order: referenced rows exist (404) → status /
conflicts (409) → value rules (400). See `FundTransactionServiceImpl.checkRules`.

## 5. API (`com.ark.api.<feature>`)
Mirror `api/fund/` (`api/fundtransaction/` for money and FKs):
- `CreateXRequest` / `UpdateXRequest` (or one `XRequest` if identical), `@Serdeable` + validation.
- `XResponse` with `createdTime`, `updatedTime` (never `deletedTime`).
- `XSearchRequest` (`@Introspected`, `@QueryValue` fields, `sort`, `page`, `size` with `@Min`/`@Max`).
- `XApiMapper`: BO ↔ request/response, `toFilter` (`RangeBO.of`), `toSort` (`SortApiMapper` + allowed-field
  map + default `createdTime` desc), `toPage`.
- `XController`: `@Controller("/v1/<plural>")`, `@ExecuteOn(BLOCKING)`, five endpoints; list takes
  `@Valid @RequestBean XSearchRequest`. No new exception handlers needed.
- OpenAPI annotations as in `FundController` / `FundSearchRequest` (see CLAUDE.md): `@Tag` (also declared in
  `Application`), `@Operation` with a unique `operationId` (`createX`, `listXs`, `getX`, `updateX`, `deleteX`),
  an `@ApiResponse` per status code, `@Parameter` on search fields.

## 6. Tests
- `application/fakes/InMemoryXPersistenceAdapter` + `application/<feature>/XServiceImplTest`: every rule.
- `api/<feature>/XControllerTest extends ApiTestSupport`: every endpoint × status code, `Location`,
  problem+json text, soft delete (404 + row kept), each filter, each sort field, default sort, bad params → 400.
  Add the table to `ApiTestSupport.cleanTables` (children before parents).
- `api/SchemaConstraintsTest`: one case per new CHECK / FK / unique index.

## 7. Docs
`README.md` API table and code-structure tree; `./gradlew updateOpenApiSpec` to refresh `docs/openapi.yml`;
non-trivial decisions in `docs/design/`.

## 8. Verify (don't skip)
1. `./gradlew test`: all green, including `ArchitectureTest`. If it fails, fix the code, never the rule.
2. `docker compose up -d --wait && ./gradlew run`; curl each endpoint once (201/200/204/400/404/409), check
   `\d <table>` with `docker exec arksaas-postgres psql -U arksaas`.
3. Stop the app. Report what was added and the results.
