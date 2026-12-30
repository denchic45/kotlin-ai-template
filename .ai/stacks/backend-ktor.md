# Stack Guide: Backend Ktor (`backend-ktor`)

Ktor `3.6.3` HTTP adapter module (`:app-ktor`) built on top of `:core` and `:common`.

See also: [backend-core.md](backend-core.md), [package-structure.md](../rules/package-structure.md), [logging.md](../rules/logging.md), [testing.md](../rules/testing.md).

## 1. Application Entry Point & Plugin Order

Use `EngineMain` and a single reusable `configureApp(isTest, enableSwagger)` pipeline so production and tests share the exact same setup:

```kotlin
fun main(args: Array<String>) { EngineMain.main(args) }

fun Application.module() {
    configureApp(isTest = false, enableSwagger = true)
}

fun Application.configureApp(
    isTest: Boolean = false,
    enableSwagger: Boolean = !isTest
) {
    configureKoin(isTest)
    configureSecurity()
    configureSerialization()
    configureStatusPages()
    configureMonitoring()
    configureHTTP()
    configureDatabase()
    configureRouting(enableSwagger)
}
```
Keep `configureKoin` first (plugins inject `KtorJwtService`, `DatabaseFactory`, etc.), and `configureRouting` last.

## 2. `RouteEither` & `StatusPages`

Use `RoutingContext.routeEither` in every route handler returning `Raise<ApiError>`:

```kotlin
val RouteEitherHandledKey = AttributeKey<Unit>("RouteEitherHandled")

suspend inline fun <reified T : Any> RoutingContext.routeEither(
    status: HttpStatusCode = HttpStatusCode.OK,
    crossinline block: Raise<ApiError>.() -> T
) {
    either(block).fold(
        ifLeft = { error ->
            call.attributes.put(RouteEitherHandledKey, Unit)
            call.respond(error.httpCode, error)
        },
        ifRight = { value ->
            if (value is Unit) call.respond(HttpStatusCode.NoContent)
            else call.respond(status, value)
        }
    )
}
```

In `StatusPages`:
- Map `BadRequestException` → `400 BadRequestError`.
- Map `NoSuchElementException` → `404 NotFoundError`, other `Throwable` → `500 InternalServerError`.
- Handle `status(HttpStatusCode.NotFound)` **only when** `!call.attributes.contains(RouteEitherHandledKey)` so domain `404` responses (e.g., `NoteNotFound`) are never overwritten by the generic route-not-found body.

## 3. JWT Security (`Security.kt` & `KtorJwtService`)

- `KtorJwtService(appConfig)` implements `:core`'s `JwtService` with HMAC256, `issuer`, `audience`, `realm`, and exposes `verifier`.
- Register OpenAPI bearer auth scheme: `registerBearerAuthSecurityScheme("bearerAuth", bearerFormat = "JWT", ...)`.
- Inside `authentication { jwt { ... } }`: validate `subject.toLongOrNull() != null`, and in `challenge` respond `401` with `ApiError` (`InvalidToken`).
- Expose `val ApplicationCall.userId: Long` and `val RoutingContext.userId: Long` helpers for use inside `authenticate { ... }`.

## 4. Routing & OpenAPI Documentation (`.describe`)

Annotate Ktor routes with `.describe { ... }` (using `io.ktor.openapi.jsonSchema`):

```kotlin
get("/{id}") {
    val id = NoteId(call.parameters.getUuidOrFail("id"))
    routeEither { noteService.findById(userId, id) }
}.describe {
    summary = "Get note by ID"
    tag("Notes")
    security { requirement("bearerAuth") }
    parameters {
        path("id") { required = true; schema = jsonSchema<String>() }
    }
    responses {
        HttpStatusCode.OK { schema = jsonSchema<NoteResponse>() }
        HttpStatusCode.Unauthorized { schema = jsonSchema<ApiError>() }
        HttpStatusCode.NotFound { schema = jsonSchema<ApiError>() }
    }
}
```
Serve OpenAPI/Swagger via `swaggerRoutes()` (`OpenApiDocSource.Routing`):
- `/openapi` — OpenAPI viewer
- `/swagger` — Swagger UI
- `/openapi.json` — raw JSON spec (mark `.hide()` so it does not document itself)

## 5. Configuration & Packaging

- `src/main/resources/application.conf`:
  ```hocon
  ktor {
    deployment { port = 8080; port = ${?PORT}; host = "0.0.0.0" }
    application { modules = [<base>.backend.ApplicationKt.module] }
  }
  jwt {
    audience = "jwt-audience"; audience = ${?JWT_AUDIENCE}
    secret = "default-secret-key-change-me"; secret = ${?JWT_SECRET}
  }
  database {
    url = ${?DATABASE_URL}
    user = ${?DATABASE_USER}
    password = ${?DATABASE_PASSWORD}
  }
  ```
- `configureKoin(isTest)` loads `AppConfig(ConfigFactory.load(), requireDatabase = !isTest)`.
- `src/main/resources/logback.xml` configures SLF4J/Logback output.
- Apply `template.backend.app` convention plugin for `application` + Shadow JAR packaging.
- For API integration tests (`BaseApiTest`, `ApiTestExtension`, H2), see [testing.md](../rules/testing.md).
