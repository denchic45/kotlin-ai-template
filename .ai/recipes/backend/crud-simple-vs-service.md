# Recipe: Backend CRUD — Direct `Repository` vs `Service`

Pragmatic rule to avoid pass-through boilerplate while keeping multi-domain orchestration cleanly isolated.

## 1. When to Use
| Scenario | Call from Routing | Example |
| :--- | :--- | :--- |
| Simple CRUD on one aggregate, no complex business rules | `*Repository` directly | `ProjectRepository`, `TagRepository` |
| Multi-domain orchestration spanning multiple repositories in one transaction | `*Service` | `NoteService` (coordinates note + tags + project validation) |
| Complex logic (password hashing, token rotation, external integrations) | `*Service` | `AuthService` |

## 2. What NOT to Add
- Empty pass-through `*Service` classes that only forward 1:1 to a single `*Repository`.
- Exposed `*Entity` types in any public `*Repository` or `*Service` signature (return DTO/`*Response` only).
- `Raise<ApiError>` inside DAO tables (`core/database/table/`).
- `get` / `create` / `delete` method prefixes in Repositories or Services (use `find` / `add` / `remove` / `update`).

## 3. Package Structure
```text
backend-core/src/main/kotlin/<base>.backend/<domain>/
├── <Domain>EntityExt.kt          # Entity.Companion.get(...) / requireExists(...) with Raise<ApiError>
├── <Domain>Repository.kt         # dbQuery / dbTransaction, returns DTO/Response
├── <Domain>Service.kt            # ONLY when orchestrating multiple repos or complex rules
└── <Domain>Module.kt             # Koin DI module

backend-ktor (or backend-jooby)/src/main/kotlin/<base>.backend/<domain>/
└── <Domain>Routing.kt            # Calls Repository or Service inside routeEither { ... }
```

## 4. Components & References
- Exposed helpers: `exposed-extensions` (`ilike`, `overlaps`, `exists`) — [components/INDEX.md](../../../components/INDEX.md)
- Stack guide: [backend-core.md](../../stacks/backend-core.md)
- Method naming rules: [kotlin-style.md](../../rules/kotlin-style.md)
