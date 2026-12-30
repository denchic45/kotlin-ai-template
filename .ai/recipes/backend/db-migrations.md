# Recipe: Database Migrations & Schema Evolution (Flyway)

Flyway is the **single source of truth** for database schema across production, local development, H2 unit tests, and Testcontainers PostgreSQL integration tests.

## 1. Core Rules

1. **Always use Flyway — never `SchemaUtils.create(...)`**:
   - Production, dev, H2 tests, and Testcontainers integration tests all apply versioned SQL files from `src/main/resources/db/migration/`.
   - Exposed `Table`/`Entity` definitions mirror the SQL migrations; they do not own schema creation or evolution.
2. **Never edit an already-applied migration**:
   - Follow `V{version}__{description}.sql` (double underscore), e.g., `V1__init.sql`, `V2__add_tags_table.sql`.
   - Flyway verifies checksums (`validateOnMigrate = true`); changing an existing file breaks deployed databases.
3. **Never run manual `ALTER TABLE` / DDL against a live database without an explicit user request**:
   - Always propose and add a versioned Flyway migration file instead.
4. **Keep `DATABASE_MIGRATE_ON_START` configurable**:
   - Default is `true` for local dev and single-instance deploys.
   - Set `DATABASE_MIGRATE_ON_START=false` when running migrations as a separate CI/CD step before rolling out app instances.
5. **Naming: lowercase `snake_case` & avoid SQL reserved keywords**:
   - Use unquoted lowercase `snake_case` for all tables, columns, indexes (`idx_<table>_<col>`), and constraints (`fk_...`, `uq_...`).
   - Avoid SQL/PostgreSQL/H2 reserved or keyword-like names — Exposed quotes them in lowercase (e.g., `"name"`), which breaks H2 unless `DATABASE_TO_LOWER=TRUE` is set.
   - Examples to avoid → prefer instead:
     - `user` → `users` (plural table) or `account` / `user_id`
     - `order` → `orders` / `sort_order`
     - `group` → `groups` / `user_group`
     - `name` / `value` / `type` / `key` / `status` → prefer descriptive domain names (`title`, `tag_name`, `display_name`, `token_value`, `event_type`, `item_key`) when defining new schemas.
     - `desc` / `asc` / `limit` / `offset` / `index` / `default` / `check` → `description`, `sort_dir`, `page_limit`, `page_offset`, `sort_index`, `is_default`.
   - For H2 test databases running PostgreSQL-style Flyway SQL, include `;DATABASE_TO_LOWER=TRUE` in the JDBC URL so identifier folding matches PostgreSQL (`jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`).

## 2. Test Patterns (Both Use Mandatory Flyway)

Templates and `components:backend-core` provide two complementary patterns:

| Pattern | When to Use | Gradle Task | Docker Required? |
| :--- | :--- | :--- | :--- |
| **H2 (`MODE=PostgreSQL`) + Flyway** | Fast default for CI, unit tests, route tests, repository tests | `./gradlew test` | No |
| **Testcontainers PostgreSQL + Flyway** | Verifying PostgreSQL-specific SQL (`uuid`, `ilike`, `&&`, `CASCADE`, real constraint names), `resetDatabase()`, and schema drift | `./gradlew integrationTest` | Yes |

### Pattern A: H2 (`MODE=PostgreSQL`) + Flyway (Default)

- Uses `DatabaseFactoryTest(dbName = "...")` (instance-scoped HikariCP pool with safe `close()`).
- Runs `initDatabase(factory)` twice to verify idempotency and Flyway `validateOnMigrate`.
- Runs as part of standard `./gradlew check` without Docker.
- **Limitation:** H2 may accept SQL or behave slightly differently from PostgreSQL on array operators (`&&`), `ilike`, `timestamptz`, or constraint error messages. Keep migrations ANSI/PostgreSQL-clean when you need them to run on both H2 and PostgreSQL.

### Pattern B: Testcontainers PostgreSQL + Flyway (`@Tag("integration")`)

- Uses `PostgresTestDatabase` (`components:backend-core`) or a `@Tag("integration")` test implementing `DatabaseFactory` with `PostgreSQLContainer("postgres:17-alpine")`.
- Excluded from default `./gradlew test` via `excludeTags("integration")`; executed with `./gradlew integrationTest`.
- Validates:
  1. All Flyway migrations apply cleanly on real PostgreSQL (and re-run idempotently).
  2. Zero schema drift between Exposed `Table` definitions and Flyway SQL (`SchemaUtils.statementsRequiredToActualizeScheme(*tables)` is empty — or `MigrationUtils.statementsRequiredForDatabaseMigration()` if `exposed-migration-jdbc` is added).
  3. `resetDatabase(*tables)` (`TRUNCATE TABLE ... RESTART IDENTITY CASCADE`) works cleanly on PostgreSQL.

## 3. Backward-Compatible Migrations (Expand & Contract)

When evolving a schema that already serves running clients or previous app versions:

1. **Expand**: Add new nullable column (or column with default) / new table / new index in migration `V{n}`. Deploy code that writes both old and new shapes (or reads new with fallback).
2. **Backfill**: Populate existing rows (in a separate migration or safe batch job).
3. **Switch**: Update app code to read/write only the new column/table.
4. **Contract**: After old app instances and clients are retired, drop the old column/table in migration `V{n+1}`.

Avoid renaming or dropping `NOT NULL` columns in a single step during zero-downtime deployments.

## 4. Cross-Stack Field Change Checklist

Whenever you **add, rename, or remove** a field on a persisted entity, walk through every layer in order:

1. **Shared contract (`common/`)**: Update `*Request`, `*Response`, and any query/filter DTOs.
2. **Database migration (`backend-core` / `core`)**: Add a new `V{n}__{description}.sql` (never edit an applied migration).
3. **Exposed schema & DAO**: Update `*Table.kt` and `*Entity.kt` (no `Raise` here).
4. **Backend logic**: Update `*Mapper.kt`, `*Repository.kt`, `*Service.kt`, and routing.
5. **SQL error mapping**: Update constraint handling if a new `UNIQUE` / `FK` / `NOT NULL` constraint is added (see `sql-error-mapping`).
6. **Tests**: Update unit/API tests (H2 + Flyway) and verify zero schema drift in `SchemaMigrationTest` / `PostgresMigrationIntegrationTest` (`@Tag("integration")`).
7. **OpenAPI / docs**: Regenerate/verify OpenAPI spec and Swagger UI docs if present.
8. **Client (if full-stack)**: Update client Room `@Entity`, mappers, ViewModels, UI, and verify Room schema export/migration.
9. **Local runtime**: Remind the user to restart any running backend process and recreate/migrate local client Room DB if needed.

## 5. Components & References

- `flyway-migrations` (`runMigrations`) — [components/INDEX.md](../../../components/INDEX.md)
- `postgres-test-database` (`PostgresTestDatabase`) — [components/INDEX.md](../../../components/INDEX.md)
- `sql-error-mapping` (`SqlError`, `dbTransactionCatching`) — [components/INDEX.md](../../../components/INDEX.md)
- `audit-soft-delete` (`Auditable`, `SoftDeletable`) — [components/INDEX.md](../../../components/INDEX.md)
- Stack guide: [backend-core.md](../../stacks/backend-core.md)
- Error handling: [error-handling.md](../universal/error-handling.md)
