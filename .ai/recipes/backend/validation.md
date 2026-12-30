# Recipe: Backend Request Validation (`Raise<ApiError>`)

Accumulating, framework-agnostic DTO validation that **returns the validated object** and short-circuits directly inside `routeEither { ... }` with a structured `400 Bad Request`.

## 1. Why NOT Client `validator` or Ktor `RequestValidation`?
- `components:common` `validator` is **client-only** (form UX in Compose/ViewModels).
- Ktor `RequestValidation` plugin is Ktor-only (does not work in Jooby or `:core` unit tests), returns flat `List<String>` instead of structured field errors, and throws exceptions instead of using Arrow `Raise<ApiError>`.

## 2. Error Contract (`templates/common/ApiError.kt`)
```kotlin
@Serializable
data class FieldViolation(
    val field: String,
    val code: String,    // machine key for client localization: "blank", "invalid_email", "min_length"
    val message: String, // human-readable default message
)

@Serializable
@SerialName("invalid_request")
data class InvalidRequest(
    val violations: List<FieldViolation>,
) : FailedValidation() {
    override val message: String = "Request has invalid fields"
}
```

## 3. Framework Usage (Zero Boilerplate)

- **Ktor** (`RouteEither.kt`): `receiveValidated<T> { ... }` (wraps `call.receive<T>().validated(block)` inside `routeEither`, which accepts a `suspend Raise<ApiError>.() -> T` block).
- **Jooby** (`RouteEither.kt`): `bodyValidated<T> { ... }` (wraps `ctx.body<T>().validated(block)`).
- **Core / Services / Query DTOs**: `dto.validated { ... }` (or `dto.validateOrRaise(onInvalid = { ... }) { ... }` when using the standalone `request-validation` component).

```kotlin
// Ktor route
post("/register") {
    routeEither {
        val request = receiveValidated<RegisterRequest> {
            email("email", it.email)
            lengthIn("password", it.password, 8..128)
            notBlank("nickname", it.nickname)
        }
        authService.register(request)
    }
}

// Jooby route
post("/register") {
    routeEither {
        val request = bodyValidated<RegisterRequest> {
            email("email", it.email)
            lengthIn("password", it.password, 8..128)
            notBlank("nickname", it.nickname)
        }
        authService.register(request)
    }
}
```
Because validation **returns the validated `T`**, downstream code cannot accidentally touch an unvalidated request object.

## 4. Available Checks (`ValidationScope`)
- Strings: `notBlank`, `minLength`, `maxLength`, `lengthIn`, `email`, `matches`, `uuid`.
- Numbers: `min`, `max`, `inRange` (`Int` and `Long`).
- General & nesting: `check(field, condition, code, message)`, `violation(field, code, message)`, `nested("address") { ... }`.
- All violations are accumulated in a single pass so the client can highlight every invalid field at once.

## 5. Standard Ktor Mechanisms vs `Raise<ApiError>`
- Keep **syntax/type errors** (malformed JSON, missing/invalid path param like `/notes/not-a-uuid`) in `StatusPages` / Jooby `error {}` → `400 BadRequestError`.
- Keep **value/business rules** (DTO fields, query ranges, domain preconditions) in `ValidationScope` / `Raise<ApiError>`.
- Do **not** duplicate type parsers inside `ValidationScope`; parse with `Parameters` first, then run `.validated { ... }` on the typed object.

## 6. Components & References
- Component: `request-validation` — [components/INDEX.md](../../../components/INDEX.md)
- Template core: `templates/backend-core/.../core/validation/Validation.kt`
- Error handling chain: [error-handling.md](../universal/error-handling.md)
