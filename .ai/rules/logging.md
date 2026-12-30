# Logging Conventions

Consistent, secret-safe logging across client apps (Kermit) and backend services (SLF4J / Logback / `kotlin-logging`).

## 1. Client Logging (Kermit `2.1.0`)

Initialize logging **before** `startKoin` so startup and DI logs use the configured writer and severity:

```kotlin
fun initLogging(isDebug: Boolean) {
    Logger.setLogWriters(platformLogWriter())
    Logger.setMinSeverity(if (isDebug) Severity.Verbose else Severity.Warn)
}
```

### Platform Entry Points
- **Android**: determine `isDebug` from `ApplicationInfo.FLAG_DEBUGGABLE` and call `initLogging(isDebug)` before `startKoin`. Pass `logger(KermitKoinLogger(Logger.withTag("koin")))` (do not combine with `androidLogger()`).
- **Desktop (JVM)**: call `initLogging(isDebug = true)` before `application { ... }`.
- **iOS**: call `initLogging(isDebug = Platform.isDebugBinary)` in `MainViewController`.

### Tag Hierarchy
Use top-level system loggers for cross-cutting concerns:
- `AuthLogger` (`auth`) — token refresh, session expiry, auth failures.
- `KtorLogger` (`ktor`) — HTTP requests/responses via Ktor `Logging` plugin.
- `SyncLogger` (`sync`) — offline queue and retry loops.
- `NavLogger` (`nav`) — router tab switches and backstack mutations.
- `ErrorLogger` (`error`) — unhandled failures in `ErrorHandlerImpl.launchSafe`.
- Feature loggers (e.g., `NoteLogger` (`note`)).

For classes (ViewModels, repositories), use a scoped helper:
```kotlin
inline fun <reified T : Any> T.createLogger(parentLogger: Logger? = null): Logger {
    val className = T::class.simpleName ?: "Unknown"
    return if (parentLogger != null && parentLogger.tag.isNotEmpty()) {
        parentLogger.withTag("${parentLogger.tag}:$className")
    } else {
        Logger.withTag(className)
    }
}
```

### Ktor Client Integration
- Route Ktor logs through `KtorLogger.d { message }`.
- Set `LogLevel.ALL` only when `Logger.config.minSeverity <= Severity.Debug`; otherwise `LogLevel.NONE`.
- Always sanitize `HttpHeaders.Authorization` via `sanitizeHeader` so bearer tokens are never logged.

```kotlin
install(Logging) {
    logger = object : io.ktor.client.plugins.logging.Logger {
        override fun log(message: String) {
            KtorLogger.d { message }
        }
    }
    level = if (Logger.config.minSeverity <= Severity.Debug) LogLevel.ALL else LogLevel.NONE
    sanitizeHeader { header -> header == HttpHeaders.Authorization }
}
```

## 2. Backend Logging (SLF4J + Logback `1.5.37` + `kotlin-logging` `8.0.4`)

- Define named loggers via `kotlin-logging`:
  ```kotlin
  val authLogger = KotlinLogging.logger(name = "auth")
  val searchLogger = KotlinLogging.logger(name = "search")
  ```
- **Ktor**: install `CallId` (`ktor-server-call-id`) and `CallLogging` (`callIdMdc("requestId")`) in `configureMonitoring()`, and pass `slf4jLogger()` to Koin.
- **Jooby**: configure `logback.xml` in `conf/`, propagate `X-Request-Id` into `MDC("requestId")` via a root `use(Route.Filter { ... })` (clearing it in `finally`), and use `ctx.router.log` in the global error handler or `kotlin-logging` in services/routes.

### Request Correlation (`X-Request-Id` / MDC)
- Incoming `X-Request-Id` (up to 128 non-blank chars) is preserved; otherwise a UUID is generated and echoed in the `X-Request-Id` response header.
- Both `logback.xml` templates include `[%X{requestId:--}]` in the pattern and respect `LOG_LEVEL` (default `INFO`).

### Production Structured JSON Logs
To switch a service to JSON logs in production:
1. Add `net.logstash.logback:logstash-logback-encoder` to the backend app dependencies.
2. Uncomment the `LogstashEncoder` block in `logback.xml` (or select it via Logback `<if>` / profile config).
3. Ensure `requestId` stays included via `<includeMdcKeyName>requestId</includeMdcKeyName>`.

## 3. Shared Rules
1. **Use lazy lambdas** so formatting is skipped when filtered out:
   ```kotlin
   logger.d { "Loaded ${items.size} notes" } // Good
   logger.d("Loaded ${items.size} notes")   // Avoid
   ```
2. **Never log secrets or PII**: no passwords, raw JWTs, refresh tokens, or sensitive user fields.
3. **Severity guidelines**:
   - `v` / `d`: detailed control flow, navigation stack, sync queues, debug HTTP traces.
   - `i`: key lifecycle milestones (startup, token rotated, entity synced).
   - `w`: recoverable issues (bad request, transient network failure, retry scheduled).
   - `e`: permanent failures and unhandled exceptions.
