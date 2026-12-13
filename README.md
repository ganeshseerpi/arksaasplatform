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
curl -i -X POST localhost:8080/tenants -H 'Content-Type: application/json' -d '{"name":"acme"}'
curl "localhost:8080/tenants?name=ac&page=0&size=20"
curl localhost:8080/health
```

## API

| Endpoint | Success | Errors |
|----------|---------|--------|
| `POST /tenants` | **201** + `Location: /tenants/{id}` | 400 invalid body, 409 duplicate name |
| `GET /tenants?name=&page=0&size=20` | **200**, one page sorted by name | 400 bad `page`/`size` |
| `GET /tenants/{id}` | **200** | 404 |
| `PUT /tenants/{id}` | **200** | 400, 404, 409 |
| `DELETE /tenants/{id}` | **204** | 404 |
| `GET /health` | **200** `UP` (503 if the database is down) | |

- `name` filters tenants whose name contains the text, ignoring case. `%` and `_` are matched literally.
- `page` is zero-based; `size` is 1 to 100 (default 20).
- Responses include `createdTime` (set once, on create) and `updatedTime` (set on create and on every
  update), both in UTC ISO-8601.
- Errors use [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807) `application/problem+json`, for example:

  ```json
  { "type": "about:blank", "status": 409, "title": "Conflict", "detail": "Tenant 'acme' already exists" }
  ```

## Code structure

Packages are organised by **layer first, then feature**:

```
com.ark
├── api/                      HTTP layer
│   ├── common/               PageResponse
│   ├── error/                domain exception → problem+json (404, 409)
│   └── tenant/               TenantController, request/response objects, TenantApiMapper
├── application/              use cases and business rules
│   └── tenant/               TenantService (interface), TenantServiceImpl
├── domain/                   business objects (BO suffix) and exceptions; plain Java
│   ├── common/               PageBO, PageRequestBO
│   └── tenant/               TenantBO, TenantNotFoundException, DuplicateTenantException
└── adapter/                  database access only
    └── persistence/tenant/   TenantPersistenceAdapter (interface), TenantPersistenceAdapterImpl,
                              TenantEntity, TenantJdbcRepository, TenantEntityMapper
```

How a request flows:

```
TenantController ─▶ TenantService ─▶ TenantPersistenceAdapter ─▶ TenantJdbcRepository ─▶ Postgres
   (api)            (interface)        (interface)                 (Micronaut Data)
      request/response ⇄ BO                    BO ⇄ TenantEntity
```

Rules (checked by `ArchitectureTest`, so breaking them fails the build):

- `api` → `application` → `adapter`; every layer may use `domain`.
- `api` never uses `adapter`; `adapter` never uses `application` or `api`; `domain` uses no other layer and
  no framework classes.
- Callers use interfaces only (`TenantService`, `TenantPersistenceAdapter`), never `*Impl` classes.
- `TenantEntity` and `TenantJdbcRepository` stay inside the adapter; the service only sees BOs.

Each layer has its own object types: `*Request`/`*Response` in `api`, `*BO` in `domain`, `*Entity` in
`adapter`. Mappers convert between them at the layer boundary.

**Adding a new feature** (for example `user`): create `domain/user`, `adapter/persistence/user`,
`application/user` and `api/user` following the tenant files, plus a Flyway migration.
The full conventions are in [`CLAUDE.md`](CLAUDE.md). With Claude Code, run
`/new-entity User email:string displayName:string?` to scaffold one end to end.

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

`./gradlew run` sets `MICRONAUT_ENVIRONMENTS=dev` (see `build.gradle`). To point
at another database, set environment variables:

```bash
DB_URL=jdbc:postgresql://myhost:5432/mydb DB_USERNAME=me DB_PASSWORD=secret ./gradlew run
```

**Running from IntelliJ:** add the environment variable
`MICRONAUT_ENVIRONMENTS=dev` to the `Application` run configuration.

## Database migrations

Add new Flyway scripts to `src/main/resources/db/migration`, named
`V<n>__<description>.sql` (for example `V2__add_users.sql`). They run
automatically on startup. Never edit a migration after it has been applied.

## Tests

```bash
./gradlew test
```

| Test | What it covers | Needs Docker |
|------|----------------|--------------|
| `TenantServiceImplTest` | business rules, against an in-memory fake adapter | no |
| `TenantControllerTest` | every endpoint and status code against a real Postgres | yes |
| `ArchitectureTest` | the layer rules above | no |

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
