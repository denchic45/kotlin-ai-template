# Kotlin Style & Conventions

Shared language, error-handling, compiler, and naming conventions across all stacks.

## 1. Functional Error Handling (Arrow `2.4.0`)

Use Arrow's typed error model instead of throwing exceptions for expected domain or network failures.

| Context | Type / Mechanism | Usage |
| :--- | :--- | :--- |
| Backend domain / repository | `context(raise: Raise<ApiError>)` | Fail fast with typed `ApiError` subclasses (`NoteNotFound`, `TagNotFound`, etc.) |
| Backend HTTP adapter | `either { ... }` inside `routeEither` | Automatically maps `Left(ApiError)` to HTTP status + JSON error body |
| Client network / mutation | `RequestResult<T>` (`Either<Failure, T>`) | Returned by repositories and API clients |
| Client offline-first stream | `Flow<Ior<Failure, T>>` | Carries cached data alongside optional sync failure |

```kotlin
// Backend: entity lookup in Raise context
context(raise: Raise<ApiError>)
fun TagEntity.Companion.get(userId: Long, id: TagId): TagEntity =
    raise.ensureNotNull(findByUser(id.value, userId)) { TagNotFound(id) }

// Client: safe mutation via ErrorHandler delegate (no manual try-catch)
fun onSaveClick(onSuccess: () -> Unit) {
    launchSafe(loadingMode = LoadingMode.Delayed()) {
        noteRepository.update(noteId, request).onRight { onSuccess() }
    }
}
```

### Rules
- Use `ensure` / `ensureNotNull` for precondition checks inside `Raise` blocks.
- Do not write raw `try-catch` in ViewModels or repositories to swallow domain/HTTP errors.
- Exceptions are reserved for truly unexpected programmer errors or infrastructure crashes.

## 2. Compiler Features

The shared build setup enables modern Kotlin features via `templates/build-logic`:

### Context Parameters (`-Xcontext-parameters`)
Use named context parameters for implicit capabilities (`Raise`, `ViewModel`):
```kotlin
context(raise: Raise<ApiError>)
fun findById(userId: Long, id: NoteId): NoteResponse = dbQuery {
    NoteEntity.get(userId, id).toResponse()
}

context(viewModel: ViewModel)
fun launchSafe(block: suspend () -> RequestResult<*>): Job
```

### Explicit Backing Fields (`-Xexplicit-backing-fields`)
Prefer explicit backing fields where supported to avoid boilerplate `_prop` / `prop` pairs for read-only public state when clean.

### Kotlin 2.4+ / 2.5.0 Migration Note
In Kotlin language version 2.4+, the compiler emits warnings that `-Xcontext-parameters` and `-Xexplicit-backing-fields` are redundant because they are enabled by default. When migrating projects to the root catalog version (**Kotlin `2.5.0`**), remove redundant compiler flags from `ConventionUtils.kt` and module scripts and resolve any resulting conflicts.

## 3. Naming Conventions

### General
- Types, classes, interfaces, objects: `PascalCase`.
- Functions, properties, variables: `camelCase`.
- Constants: `UPPER_SNAKE_CASE`.
- Strongly typed IDs: `@Serializable @JvmInline value class <Entity>Id(val value: Uuid)` (e.g., `NoteId`, `ProjectId`, `TagId`).
- All network DTOs, navigation destinations, navigation results, and `ApiError` subclasses must be `@Serializable`.

### Backend Layer Prefixes
| Layer | Allowed Prefixes | Forbidden Prefixes | Notes |
| :--- | :--- | :--- | :--- |
| Exposed DAO (`core/database/table/`) | `get`, `create`, `delete`, `find` | Any method using `Raise` | Pure SQL/Exposed only |
| Entity extensions (`*EntityExt.kt`) | `get`, `requireExists` | `find`, `*orRaise` | `Entity.Companion` extensions with `Raise<ApiError>` |
| Repository (`*Repository.kt`) | `find`, `add`, `remove`, `update`, `requireExists`, `checkExists` | `get`, `create`, `delete` | Public data API; returns DTO/Response, never `*Entity` |
| Service (`*Service.kt`) | `find`, `add`, `remove`, `update` | `get`, `create`, `delete` | Do not repeat entity name (`update`, not `updateNote`) |

### Client Layer Naming
- Screen state: `<Feature>UiState` (`data class`, immutable fields only).
- Draft / editable form state: `<Feature>Draft`.
- Public state flow: `uiState` (private backing `_uiState`).
- Direct reactive stream: plural entity name (`projects`, `notes`).
- Boolean flags: `is<State>` / `has<State>` (`isLoading`, `isPinned`, `hasUnsavedChanges`).
- User action methods in ViewModel: `on<Action>` (`onSaveClick`, `onTitleChange`, `onTogglePin`, `onRefresh`, `onBack`).
- Private ViewModel helpers: imperative verbs (`loadNotes`, `syncDraft`, `applyFilter`).
- Resources: lowercase `snake_case`; icons `ic_`, images `img_`, backgrounds `bg_`.

## 4. Code Quality Guidelines
- Prefer immutable collections (`List`, `Set`, `Map`) in `UiState` and DTOs.
- Keep `commonMain` 100% free of Android/JVM/iOS framework imports.
- Prefer composition over inheritance (interface delegation for ViewModel handlers).
- Avoid pass-through boilerplate classes (e.g., empty `*Service` wrapping a single `*Repository`).
