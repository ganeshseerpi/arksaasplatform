# arksaasplatform — project rules

Micronaut 5 + Java 25 + PostgreSQL (Micronaut Data JDBC, Flyway). To add an entity end to end, use the
`/new-entity` skill.

**`tenant` is a proof of concept and will be deleted.** Until then it is the pattern to copy: mirror its
files' structure, but new entities must not reference it (no FK to `tenant`, no `tenant_id`, no imports
from `*.tenant` packages). Once a real entity exists, it becomes the pattern to copy instead.

## Commands
- Run locally: `docker compose up -d --wait && ./gradlew run` (uses the `dev` environment → local Postgres)
- Tests: `./gradlew test` (needs Docker; Test Resources starts a throwaway Postgres)
- Reset local DB: `docker compose down -v && docker compose up -d --wait`

## Package layout: layer first, then feature
```
com.ark.api.<feature>                   Controller, *Request, *Response, *ApiMapper
com.ark.api.error                       domain exception → problem+json handlers
com.ark.api.common                      PageResponse
com.ark.application.<feature>           <X>Service (interface), <X>ServiceImpl
com.ark.domain.<feature>                <X>BO, <X>NotFoundException, Duplicate<X>Exception
com.ark.domain.common                   PageBO, PageRequestBO
com.ark.adapter.persistence.<feature>   <X>PersistenceAdapter (interface), <X>PersistenceAdapterImpl,
                                        <X>Entity, <X>JdbcRepository, <X>EntityMapper
```

## Layer rules (enforced by `ArchitectureTest`; never weaken it to make code pass)
- Calls go `api → application → adapter`. Every layer may use `domain`. Nothing calls `api`.
- `api` never touches `adapter`. `adapter` never touches `application` or `api`.
- Callers depend on **interfaces** (`<X>Service`, `<X>PersistenceAdapter`), never on `*Impl`.
- `domain` is plain Java: no `io.micronaut.*` or `jakarta.*` imports.
- The persistence adapter takes and returns **BOs only**. `<X>Entity`, `<X>JdbcRepository` and
  `<X>EntityMapper` are **package-private** and never leave `adapter.persistence.<feature>`.
- Business rules (uniqueness, existence, invariants) live in `<X>ServiceImpl`, not controllers or adapters.
- Transactions: `@Transactional` on service methods (`readOnly = true` for reads). Not on controllers.

## Objects and naming
- One type per layer: `*Request`/`*Response` (api, `@Serdeable` records) ⇄ `*BO` (domain records)
  ⇄ `*Entity` (adapter, `@MappedEntity` record). Hand-written static mappers at each boundary.
- Domain models end in `BO`. Exceptions don't.
- Request records carry Jakarta validation (`@NotBlank`, `@Size(max = …)` matching the column).
- Don't expose entities or BOs in HTTP responses; don't accept BOs in request bodies.

## HTTP conventions
| Operation | Success | Errors |
|---|---|---|
| `POST /<plural>` | 201 + `Location: /<plural>/{id}` (`HttpResponse.created(body, uri)`) | 400, 409 |
| `GET /<plural>?filters&page&size` | 200 `PageResponse<…>` | 400 |
| `GET /<plural>/{id}` | 200 | 404 |
| `PUT /<plural>/{id}` | 200 | 400, 404, 409 |
| `DELETE /<plural>/{id}` | 204 (`@Status(NO_CONTENT)`) | 404 |

- Controllers: `@ExecuteOn(TaskExecutors.BLOCKING)` (JDBC is blocking), `@Body @Valid`, return mapped responses.
- Errors are `application/problem+json`. Throw domain exceptions; map each one in `api/error` with an
  `ExceptionHandler` that calls `ProblemResponses.of(request, status, message)`. Domain exception messages
  are shown to clients, so write them for clients and never include internals.
- Lists are always paginated: `page` zero-based (default 0), `size` 1–`PageRequestBO.MAX_SIZE` (default 20),
  sorted deterministically. Never return an unbounded list.

## Database
- Every table: `id BIGSERIAL PRIMARY KEY`, `created_time` and `updated_time` `TIMESTAMPTZ NOT NULL DEFAULT now()`.
  Entities map them with `@DateCreated` / `@DateUpdated`; no other code sets them.
- Column names are snake_case; Java fields camelCase (Micronaut maps them automatically).
- Prefer Micronaut Data **derived query methods**; use `@Query` only when a name can't express it.
  Filtering happens in SQL, never by loading rows and filtering in Java.
- Text "contains" search: `findBy<Field>Ilike` with `%…%`, escaping `\`, `%`, `_` in the adapter.
- Unique constraints are also checked in the service (→ 409); the adapter turns SQLState `23505` into the
  duplicate exception to cover races.
- Add indexes for foreign keys and for columns that are filtered or sorted on.

## Migrations (Flyway, `src/main/resources/db/migration`)
- Name `V<n>__<description>.sql`, next number in sequence.
- **Never edit a migration that has been applied to any shared or deployed database**; add a new one.
  (Before anything is shared, merging into an earlier script is OK, followed by a local DB reset.)

## Tests (required for every feature)
- `application/<feature>/<X>ServiceImplTest`: plain JUnit against an in-memory fake
  `<X>PersistenceAdapter` (no Micronaut, no Docker). Cover every business rule.
- `api/<feature>/<X>ControllerTest`: `@MicronautTest(transactional = false)` with `HttpClient`, real
  Postgres. Cover every status code above, the `Location` header and problem+json bodies. Clean tables in
  `@BeforeEach` through `DelegatingDataSource.unwrapDataSource(dataSource)`.
- Compare timestamps at millisecond precision (Postgres stores microseconds).

## Removing the tenant POC (when asked)
- Delete `tenant` packages in all four layers, its two exception handlers in `api/error`, and its tests.
- **Keep** the shared pieces: `PageBO`, `PageRequestBO`, `PageResponse`, `ProblemResponses`, `ArchitectureTest`.
- Drop the table with a new `V<n>__drop_tenant.sql` (don't delete `V1`) unless no database has been shared yet.
- Point this file and the `/new-entity` skill at a remaining entity as the pattern to copy.

## Docs
Keep `README.md` in sync: API table and code-structure section when endpoints or packages change.
