# Stack Guide: Backend Core (`backend-core`)

Framework-agnostic backend domain and database layer (`:core`). It depends **only** on `:common` and has zero dependencies on Ktor or Jooby.

See also: [kotlin-style.md](../rules/kotlin-style.md), [package-structure.md](../rules/package-structure.md), [testing.md](../rules/testing.md).

## 1. Responsibilities

`:core` owns everything shared across HTTP adapters:
- `AppConfig` (Typesafe Config wrapper for `jwt.*` and `database.*`, including `maxPoolSize`, `connectionTimeoutMs`, `migrateOnStart`).
- `DatabaseFactory : AutoCloseable` (`dataSource: DataSource`, `connect()`, `close()` — `DatabaseFactoryImpl` for PostgreSQL/HikariCP, `DatabaseFactoryTest` for instance-scoped H2 in-memory).
- `initDatabase(databaseFactory, migrateOnStart, ...)` (mandatory **Flyway** migrations; never `SchemaUtils.create(...)`) and dialect-aware `resetDatabase()` (PostgreSQL `TRUNCATE ... RESTART IDENTITY CASCADE`, H2 `SET REFERENTIAL_INTEGRITY`).
- Versioned SQL migrations in `src/main/resources/db/migration/V{n}__{description}.sql`.
- Pure Exposed `1.6.2` tables and `*Entity` DAOs in `core/database/table/`.
- Transaction helpers in `core/database/transaction/`.
- Entity lookup extensions `*EntityExt.kt` using `Raise<ApiError>`.
- Repositories (`*Repository.kt`) and domain services (`*Service.kt`).
- Abstract `JwtService` interface (`fun generateToken(userId: Long): String`).
- Koin DI modules (`coreModule`, `databaseModule`, `authModule`, `userModule`, `noteModule`, `projectModule`, `tagModule`).

## 2. Exposed DAO vs `*EntityExt.kt` vs Repository

Keep data access split into three clear layers:

1. **DAO (`core/database/table/*Table.kt`)**: pure SQL/Exposed definitions. No `Raise`, no `ApiError`. Always filter directly by `userId: Long` to avoid extra `SELECT` queries on `users`.
2. **Entity Extensions (`<domain>/<Domain>EntityExt.kt`)**: `Entity.Companion` extensions in `context(raise: Raise<ApiError>)` named `get(...)` and `requireExists(...)` (no `orRaise` suffix). Reusable across any repository.
3. **Repository (`<domain>/<Domain>Repository.kt`)**: public data API. **Never accepts or returns `*Entity`** — only primitives, value-IDs, DTOs, and `*Response` models.

```kotlin
// TagEntityExt.kt — reusable lookup with Raise<ApiError>
context(raise: Raise<ApiError>)
fun TagEntity.Companion.get(userId: Long, id: TagId): TagEntity =
    raise.ensureNotNull(findByUser(id.value, userId)) { TagNotFound(id) }

context(raise: Raise<ApiError>)
fun TagEntity.Companion.get(userId: Long, tagIds: List<TagId>): List<TagEntity> {
    if (tagIds.isEmpty()) return emptyList()
    val entities = findByUserAndIds(userId, tagIds.map { it.value }).toList()
    val foundIds = entities.map { it.id.value }.toSet()
    val missing = tagIds.firstOrNull { it.value !in foundIds }
    if (missing != null) raise.raise(TagNotFound(missing))
    return entities
}

context(raise: Raise<ApiError>)
fun TagEntity.Companion.requireExists(userId: Long, id: TagId): Unit {
    get(userId, id)
}
```

## 3. Repository Usage Example

```kotlin
context(raise: Raise<ApiError>)
fun add(
    userId: Long,
    request: NoteRequest,
    tagIds: List<TagId> = emptyList()
): NoteResponse = dbTransaction {
    val user = UserEntity.get(userId)
    val project = request.projectId?.let { ProjectEntity.get(userId, it) }
    val entity = NoteEntity.new {
        this.user = user
        this.project = project
        this.title = request.title
        this.content = request.content
    }
    if (tagIds.isNotEmpty()) {
        entity.tags = SizedCollection(TagEntity.get(userId, tagIds)) // single SQL query + validation
    }
    entity.toResponse()
}
```

## 4. Transaction Boundaries

Helpers in `core/database/transaction/Transaction.kt`:
- **`dbQuery { ... }`**: synchronous `SELECT` with `readOnly = true`.
- **`dbTransaction { ... }`**: synchronous `INSERT`/`UPDATE`/`DELETE`. Any `raise(...)` inside triggers an automatic Exposed rollback.
- **`suspendDbQuery { ... }` / `suspendDbTransaction { ... }`**: async variants running on `Dispatchers.IO`.
- **`dbTransactionCatching(onSqlError = { ... }) { ... }`**: from `sql-error-mapping` (`components:backend-core`), maps SQL states (`23505`, `23503`, `23502`, `22P02`, `40001`) into `Raise<ApiError>` instead of leaking `500 InternalServerError`.

```kotlin
// SqlErrorMapping usage in a repository or service
context(raise: Raise<ApiError>)
fun addUser(request: RegisterRequest): UserResponse = dbTransactionCatching(
    onSqlError = { error ->
        when (error) {
            is SqlError.UniqueViolation if error.constraintName == "users_email_key" ->
                EmailAlreadyUse // domain ApiError
            is SqlError.InvalidTextRepresentation -> BadRequestError("Invalid input syntax")
            else -> null // rethrow unexpected SQL errors
        }
    }
) {
    UserEntity.new {
        email = request.email.trim().lowercase()
        passwordHash = hashPassword(request.password)
    }.toResponse()
}
```

```kotlin
// AuditExtensions usage (opt-in Auditable / SoftDeletable)
object NotesTable : UuidTable("notes", "note_id"), Auditable, SoftDeletable {
    val title = text("title")
    override val createdAt = timestamp("created_at")
    override val updatedAt = timestamp("updated_at")
    override val deletedAt = timestamp("deleted_at").nullable()
}

// Repository queries & mutations
NotesTable.insert {
    it[title] = request.title
    it.setCreatedAndUpdated(NotesTable)
}
NotesTable.selectAll().where { NotesTable.notDeleted() }
NotesTable.update({ NotesTable.id eq id.value }) {
    it[title] = request.title
    it.touchUpdatedAt(NotesTable)
}
NotesTable.update({ NotesTable.id eq id.value }) {
    it.markDeleted(NotesTable)
}
```

Exposed transactions are reentrant: services open the outer `dbTransaction` when orchestrating multiple repositories, and repositories also wrap their own methods as a safety net for direct route calls.

## 5. Repository vs Service Rule

Avoid empty pass-through services:
- **Create a `*Service`** only for multi-domain orchestration (single transaction spanning multiple repositories/external systems) or complex logic (password hashing, token rotation in `AuthService`).
- **Call `*Repository` directly** from routing for straightforward single-entity CRUD (`ProjectRepository`, `TagRepository`).

## 6. Koin, Configuration & Database Testing

- Register `DatabaseFactory` via `databaseModule(isTest: Boolean = false)` (switches between `DatabaseFactoryImpl` and H2 `DatabaseFactoryTest`). Close the pool on server shutdown (`ApplicationStopped` in Ktor, `onStop` in Jooby).
- **Flyway is always used** across prod, dev, H2 tests, and Testcontainers. Both test patterns are provided:
  - **H2 (`MODE=PostgreSQL`) + Flyway** (`./gradlew test`): fast default, no Docker required.
  - **Testcontainers PostgreSQL + Flyway** (`./gradlew integrationTest`, `@Tag("integration")`): validates real PostgreSQL SQL, `resetDatabase()`, and schema drift against Exposed tables.
- Local PostgreSQL setup is provided via `docker-compose.yml` and `.env.example` (never store DB credentials in IDE run configs).
- Keep `JwtService` as an interface in `:core`; bind the concrete implementation (`KtorJwtService` or `JoobyJwtService`) inside each HTTP adapter's `jwtModule`.
- Apply `template.backend.core` convention plugin in `core/build.gradle.kts`.
- See [db-migrations.md](../recipes/backend/db-migrations.md) for migration rules, expand & contract, and the cross-stack field change checklist.
- Backend recipes: [pagination.md](../recipes/backend/pagination.md), [validation.md](../recipes/backend/validation.md), [file-storage.md](../recipes/backend/file-storage.md).
