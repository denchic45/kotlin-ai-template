# Recipe: End-to-End Error Handling

Single typed error chain from backend Exposed lookup all the way to Compose rendering — zero raw `try-catch` for expected failures.

## 1. When to Use
- Every full-stack, backend, or client feature that can return domain, validation, or network errors.

```mermaid
flowchart LR
    DAO["Exposed DAO / SQL (no Raise)"]
    SqlMap["sql-error-mapping (23505/23503/22P02 → Raise)"]
    Ext["*EntityExt (Raise&lt;ApiError&gt;)"]
    Route["routeEither (HTTP + JSON)"]
    Api["ApiResult&lt;T&gt; (Either&lt;ApiError, T&gt;)"]
    Repo["Repository (DataFailure / RequestResult / Ior)"]
    VM["ViewModel (ErrorHandler / UiError with UiText)"]
    UI["Compose (getStringResource / rememberPainter)"]

    DAO --> SqlMap --> Ext --> Route --> Api --> Repo --> VM --> UI
```

## 2. What NOT to Add
- Manual `try-catch` blocks in ViewModels or repositories for expected HTTP/domain errors.
- `Raise<ApiError>` inside Exposed DAO tables/entities (keep it in `*EntityExt.kt`).
- `UiError`, `UiText`, `UiImage`, or `Res.*` inside `:client-data` or repositories.
- `val errorMessage: String?` in `UiState` for network/action errors (dispatch via `EventHandler` / `ErrorHandler`).
- Mapping `DataFailure → UiError` inside `@Composable` UI — do it in the **ViewModel** (where `UiError` holds pure `UiText`/`UiImage` data).

## 3. Layer Boundaries
| Layer | Error Type | Responsibility |
| :--- | :--- | :--- |
| `common/` | `ApiError` (`@Serializable`, `httpCode`) | Shared wire contract |
| Backend SQL boundary | `SqlError` → `Raise<ApiError>` | Translate constraint/syntax errors (`23505`, `23503`, `23502`, `22P02`, `40001`) via `dbTransactionCatching` / `mapSqlException` |
| Backend `:core` | `Raise<ApiError>` | Domain preconditions (`ensureNotNull`, `raise`) |
| Backend HTTP | `routeEither` / `StatusPages` / `error {}` | Serialize `ApiError` with matching HTTP status |
| Client `:client-data` | `DataFailure` (`RequestResult<T>` / `Ior<DataFailure, T>`) | Wrap network/timeout/HTTP failures via `safeFetch` |
| Client ViewModel | `UiError` (`UiText`, `UiImage`, `displayType`) | Map `DataFailure → UiError` via `ErrorHandler` or `stateInCacheableResource` |
| Client Compose | Resolved `String` / `Painter` | Render `getStringResource()` / `rememberPainter()` |

## 4. `ApiError` ↔ HTTP Status ↔ SQL `sqlState` Matrix
| HTTP Status | `ApiError` Type | SQL `sqlState` (`SqlError`) | Typical Cause / Example |
| :--- | :--- | :--- | :--- |
| `400 Bad Request` | `BadRequestError` / `InvalidRequest(violations)` | `22P02` (`InvalidInput`), `23502` (`NotNullViolation`) | Malformed path/query/UUID, failed DTO validation, null in `NOT NULL` column |
| `401 Unauthorized` | `UnauthorizedError` (add per app if needed) | — | Missing, expired, or invalid JWT / credentials |
| `403 Forbidden` | `ForbiddenError` (add per app if needed) | — | Authenticated user lacks permission for the resource |
| `404 Not Found` | `NotFoundError` | — | Entity missing or outside caller's scope (`ensureNotNull` in `*EntityExt.kt`) |
| `409 Conflict` | `ConflictError` (add per app, e.g. `EmailAlreadyUse`) | `23505` (`UniqueViolation`), `40001` (`SerializationFailure`) | Duplicate unique key, concurrent write conflict |
| `422 Unprocessable Entity` | `UnprocessableEntityError` | `23503` (`ForeignKeyViolation`) | Valid syntax, but violates domain rule or referenced row does not exist |
| `500 Internal Server Error` | `InternalServerError` | Unmapped `SQLException` | Unexpected server/DB failure (log full cause with `requestId`, return safe message) |

> `BadRequestError`, `InvalidRequest`, `NotFoundError`, `UnprocessableEntityError`, `InternalServerError`, `BadGatewayError`, and `UnknownError` ship in `templates/common`. Add domain-specific `401`/`403`/`409` subtypes as sealed/data classes implementing `ApiError` when introducing auth or unique-constraint flows.

## 5. Global vs Per-Screen Error Display
- **Global (`EventHandler` singleton + `AppEventHost`)**: Use for modal alert dialogs, toasts, and app-wide errors that do not depend on a specific screen's layout.
- **Per-screen (`screen-snackbar` in `components:compose`)**: Use inside a screen's own `Scaffold` when the snackbar must avoid overlapping that screen's `bottomBar`/`FAB` or display an inline `CircularProgressIndicator` inside the **Retry** action button while retrying.

## 6. Components & References
- SQL error mapping: `sql-error-mapping` (`components:backend-core`) — [components/INDEX.md](../../../components/INDEX.md)
- Data boundary: `network-bound-resource` — [components/docs/resource-wrappers.md](../../../components/docs/resource-wrappers.md)
- UI wrapper: `cacheable-resource-ui` (`components:compose`)
- Rules: [kotlin-style.md](../../rules/kotlin-style.md), [viewmodel.md](../../rules/viewmodel.md)
