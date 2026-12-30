# Stack Guide: Backend Jooby (`backend-jooby`)

Jooby `4.6.0` (Kooby DSL + Netty) HTTP adapter module (`:app-jooby`) built on top of `:core` and `:common`.

See also: [backend-core.md](backend-core.md), [package-structure.md](../rules/package-structure.md), [logging.md](../rules/logging.md), [testing.md](../rules/testing.md).

## 1. Application Entry Point (`Kooby`)

```kotlin
class Application(isTest: Boolean = false) : Kooby({
    serverOptions {
        port = 8080
        host = "0.0.0.0"
    }
    install(KoinKooby.create(isTest) { testMode ->
        modules(
            coreModule(appConfig),
            databaseModule(testMode),
            jwtModule,
            authModule,
            userModule,
            noteModule,
            projectModule,
            tagModule,
        )
    })

    error { ctx, cause, statusCode ->
        ctx.router.log.error("found `{}` error", statusCode.value(), cause)
        val message = cause.message.orEmpty()
        val response = when (statusCode) {
            StatusCode.BAD_REQUEST -> BadRequestError(message)
            StatusCode.NOT_FOUND -> NotFoundError(message)
            StatusCode.SERVER_ERROR -> InternalServerError(message)
            else -> UnknownError(statusCode.value(), message)
        }
        ctx.sendJson(response)
    }

    configureDatabase()
    authRoutes()
    userRoutes()
    noteRoutes()
    projectRoutes()
    tagRoutes()
    get("/health") { "OK" }
})

fun main(args: Array<String>) {
    runApp(args, NettyServer(), ::Application)
}
```

## 2. Koin Integration (`KoinKooby`)

`KoinKooby` implements `io.jooby.Extension` to bind Koin's lifecycle to Jooby (`app.onStop { stopKoin() }`) and provides inline helpers:
- `Kooby.get<T>(qualifier, parameters)`
- `Kooby.inject<T>(qualifier, parameters)` (lazy)

## 3. JWT Security (`AuthFilter` & `JoobyJwtService`)

- `JoobyJwtService(jwtSecret)` implements `:core`'s `JwtService` with HMAC256 (`issuer = "app-backend"`), `generateToken(userId)`, `verify(token): Result<JwtPayload>`, and `extractUserId(token)`.
- `AuthFilter(jwtService)` implements `Route.Filter`:
  1. Reads `Authorization` header, strips `"Bearer "`, throws `StatusCodeException(StatusCode.UNAUTHORIZED, ...)` if blank or invalid.
  2. Stores `ctx.setAttribute("userId", payload.userId)` and invokes `next.apply(ctx)`.
- Protect routes via DSL:
  ```kotlin
  fun Kooby.authenticated(block: Kooby.() -> Unit) {
      routes {
          use(AuthFilter(get<JoobyJwtService>()))
          block()
      }
  }

  val Context.userId: Long
      get() = getAttribute("userId")
          ?: throw IllegalStateException("userId not set. Did you forget to use AuthFilter?")
  ```

## 4. `RouteEither`

Jooby route handlers wrap `Raise<ApiError>` calls via `HandlerContext.routeEither`:
```kotlin
inline fun <reified A : Any> HandlerContext.routeEither(
    successStatus: StatusCode = StatusCode.OK,
    block: Raise<ApiError>.() -> A
): Unit = with(ctx) {
    either(block).respond(successStatus)
}
```

## 5. Configuration & Packaging

- `JoobyConfig.kt`: exposes `val Kooby.appConfig: AppConfig` wrapping `environment.config`.
- `DatabaseConfig.kt`: `Kooby.configureDatabase()` initializes Exposed via `DatabaseFactory`.
- `conf/application.conf`:
  ```hocon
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
- `conf/logback.xml`: configures Logback output.
- Apply `template.backend.app` convention plugin for `application` + Shadow JAR packaging.

## 6. Quick Comparison: Ktor vs Jooby

| Concern | Ktor (`backend-ktor`) | Jooby (`backend-jooby`) |
| :--- | :--- | :--- |
| Server / DSL | `EngineMain` + `Application.module()` | `Kooby` + `runApp(NettyServer())` |
| Koin DI | `install(Koin)` (`org.koin.ktor.plugin.Koin`) | `install(KoinKooby.create { ... })` |
| Auth guard | `authenticate { ... }` + `call.userId` | `authenticated { ... }` (`AuthFilter`) + `ctx.userId` |
| Error handler | `StatusPages` + `RouteEitherHandledKey` | `error { ctx, cause, statusCode -> ... }` |
| `RouteEither` | `RoutingContext.routeEither` (suspend) | `HandlerContext.routeEither` (non-suspend) |
| Config file | `src/main/resources/application.conf` | `conf/application.conf` |
| OpenAPI | Built-in `.describe { ... }` + `/swagger` | `io.jooby.openAPI` plugin + `OpenAPIModule()` + `jooby-swagger-ui` ([jooby-openapi.md](../recipes/backend/jooby-openapi.md)) |
