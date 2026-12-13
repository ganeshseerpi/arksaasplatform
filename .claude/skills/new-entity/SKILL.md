---
name: new-entity
description: Add a new entity end to end (migration, persistence adapter, BO, service, REST controller, error handlers, tests, README) following this project's conventions. Use when the user asks to add a new entity, resource, table or CRUD endpoints.
argument-hint: "<EntityName> <field:type> ... (e.g. Project name:string description:text?)"
---

# Add a new entity

Arguments: `$ARGUMENTS`: entity name, then fields as `name:type`, with `?` for optional
(e.g. `Project name:string description:text?`). If fields, uniqueness or the URL path are not clear,
ask before writing code.

Follow `CLAUDE.md`. Use the **`tenant` POC as the template for structure only**: open each tenant file
named below and mirror it, renaming `Tenant`/`tenant` to the new entity. Don't invent new patterns.
The new entity is independent of `tenant`: no foreign key to it, no `tenant_id` column, no imports from
`*.tenant` packages. (If `tenant` has been deleted, use the entity CLAUDE.md names as the pattern.)

## 0. Confirm the design first
State back to the user, in a short table, before writing files:
- Entity name `X`, table name (snake_case singular), URL path (`/<plural-kebab>`)
- Fields: Java type, column type, nullable, max length, unique?
- Which fields can be searched (`?field=` → `Ilike` contains search) and the default sort
- Relationships to other (non-POC) entities, if any: foreign key column, `ON DELETE` behaviour, index

Type mapping: `string` → `String`/`VARCHAR(255)`, `text` → `String`/`TEXT`, `long` → `Long`/`BIGINT`,
`int` → `Integer`/`INTEGER`, `bool` → `Boolean`/`BOOLEAN`, `decimal` → `BigDecimal`/`NUMERIC(19,4)`,
`date` → `LocalDate`/`DATE`, `instant` → `Instant`/`TIMESTAMPTZ`, `uuid` → `UUID`/`UUID`.

## 1. Migration
`src/main/resources/db/migration/V<next>__create_<table>.sql`: next free number; never edit
existing scripts. Always include `id BIGSERIAL PRIMARY KEY`, the fields, and
`created_time`/`updated_time TIMESTAMPTZ NOT NULL DEFAULT now()`. Add `UNIQUE` where agreed and indexes
for foreign keys and filtered/sorted columns.

## 2. Domain (`com.ark.domain.<feature>`), plain Java only
Mirror `domain/tenant/`:
- `XBO` record (id, fields, createdTime, updatedTime) with `newX(...)` factory and `with…` copy methods.
- `XNotFoundException(Long id)`; `DuplicateXException` only if something is unique.

## 3. Persistence adapter (`com.ark.adapter.persistence.<feature>`)
Mirror `adapter/persistence/tenant/`:
- `XEntity`: package-private `@MappedEntity("<table>")` record with `@DateCreated`/`@DateUpdated`.
- `XJdbcRepository`: package-private, extends `PageableRepository`; derived query methods only
  (`findBy…Ilike(String, Pageable)`, `existsBy…`, `existsBy…AndIdNotEqual`).
- `XEntityMapper`: package-private static Entity ⇄ BO.
- `XPersistenceAdapter`: **public interface**, BOs in and out.
- `XPersistenceAdapterImpl`: package-private `@Singleton`; escape LIKE input; map SQLState `23505` to the
  duplicate exception.

## 4. Application (`com.ark.application.<feature>`)
Mirror `application/tenant/`: `XService` interface (javadoc says which exceptions each method throws) and
`XServiceImpl` (`@Singleton`, `@Transactional`, `readOnly = true` on reads). All business rules here.

## 5. API (`com.ark.api.<feature>` and `com.ark.api.error`)
Mirror `api/tenant/` and `api/error/`:
- `CreateXRequest`, `UpdateXRequest`: `@Serdeable` records with validation matching the columns.
- `XResponse`: `@Serdeable` record including `createdTime`, `updatedTime`.
- `XApiMapper`: static BO → response and `PageBO` → `PageResponse`.
- `XController`: `@Controller("/<plural>")`, `@ExecuteOn(BLOCKING)`, five endpoints with the status codes
  from CLAUDE.md; list endpoint takes filters plus `page`/`size` with `@Min`/`@Max`.
- `XNotFoundExceptionHandler` (404), `DuplicateXExceptionHandler` (409) using `ProblemResponses`.

## 6. Tests
Mirror the tenant tests:
- `src/test/java/com/ark/application/<feature>/InMemoryXPersistenceAdapter` +
  `XServiceImplTest`: every business rule.
- `src/test/java/com/ark/api/<feature>/XControllerTest`: every endpoint × status code, `Location`,
  problem+json `detail`, pagination, search escaping, timestamps (millisecond precision). Clean the new
  table in `@BeforeEach`; if it has a FK, delete child tables first.

## 7. Docs
Update `README.md`: API table and the code-structure tree.

## 8. Verify (don't skip)
1. `./gradlew test`: all green, including `ArchitectureTest`. If it fails, fix the code, never the rule.
2. `docker compose up -d --wait && ./gradlew run`, then curl each endpoint once (201/200/204/400/404/409)
   and check the new table with `docker exec arksaas-postgres psql -U arksaas -c '\d <table>'`.
3. Stop the app. Report what was added and the results.
