# Recipe: Backend JWT Authentication (`:core` + Ktor / Jooby)

Keep JWT signing abstract in `:core` and bind the concrete verifier/filter in each HTTP adapter.

## 1. When to Use
- Any backend service protecting routes with Bearer JWT access tokens and rotated refresh tokens.

## 2. What NOT to Add
- Ktor or Jooby JWT dependencies inside `:core`.
- Plaintext refresh tokens in the database (store only hashed `token_hash`).
- Hardcoded production secrets (always read `${?JWT_SECRET}` from config/env).
- Logging raw access/refresh tokens or passwords.

## 3. Package Structure
```text
backend-core/src/main/kotlin/<base>.backend/auth/
├── JwtService.kt                 # fun interface JwtService { fun generateToken(userId: Long): String }
├── AuthService.kt                # register, login, rotateTokens (hashes passwords & refresh tokens)
└── AuthModule.kt

backend-ktor/src/main/kotlin/<base>.backend/
├── auth/KtorJwtService.kt        # Implements JwtService, exposes JWTVerifier
└── plugins/Security.kt           # registerBearerAuthSecurityScheme, jwt {}, call.userId

backend-jooby/src/main/kotlin/<base>.backend/auth/jwt/
├── JwtPayload.kt
├── JoobyJwtService.kt            # Implements JwtService + verify()
├── AuthFilter.kt                 # Route.Filter, Kooby.authenticated {}, ctx.userId
└── JwtModule.kt
```

## 4. Rate Limiting, Token Cleanup & Background Jobs

### Periodic Cleanup (`periodic-job-runner`)
For simple idempotent tasks (such as purging expired refresh tokens), prefer the lightweight coroutine-based `PeriodicJobRunner` in `components:backend-core`:

```kotlin
val cleanupJob = PeriodicJobRunner(
    name = "refresh-token-cleanup",
    interval = 1.hours,
    onError = { logger.error(it) { "Failed to clean up expired refresh tokens" } },
) {
    val deleted = RefreshTokenEntity.deleteExpired()
    if (deleted > 0) logger.info { "Deleted $deleted expired refresh tokens" }
}

// Ktor:
monitor.subscribe(ApplicationStarted) { cleanupJob.start() }
monitor.subscribe(ApplicationStopped) { cleanupJob.stop() }

// Jooby:
onStarted { cleanupJob.start() }
onStop { cleanupJob.stop() }
```
- Because `DELETE FROM refresh_tokens WHERE expires_at <= now()` is idempotent, running it on every replica is safe.
- Use `jooby-quartz` (already in `libs.bundles.jooby`) or an external Kubernetes `CronJob` / `systemd timer` only when you need complex cron expressions, persistent schedules, or cluster-wide single execution.

### Rate Limiting on `/auth/*` (Ktor)
Add `ktor-server-rate-limit` from `gradle/libs.versions.toml`:
```kotlin
install(RateLimit) {
    register(RateLimitName("auth")) {
        rateLimiter(limit = 10, refillPeriod = 60.seconds)
    }
}

routing {
    rateLimit(RateLimitName("auth")) {
        post("/auth/login") { /* ... */ }
        post("/auth/register") { /* ... */ }
    }
}
```
> **Multi-instance note:** Ktor's built-in `RateLimit` is in-memory per instance. In multi-replica deployments, enforce global rate limits at the reverse proxy / API gateway (Nginx, Traefik, Cloudflare).

## 5. Components & References
- Core contract & refresh-token table: `jwt-auth-core` (`components:backend-core`) — [components/INDEX.md](../../../components/INDEX.md)
- Password hashing: `password-hasher` (`components:backend-core`) — [components/INDEX.md](../../../components/INDEX.md)
- Background job runner: `periodic-job-runner` (`components:backend-core`) — [components/INDEX.md](../../../components/INDEX.md)
- Jooby filter & Koin glue: `jooby-auth-filter`, `jooby-koin` (`components:backend-jooby`)
- Client counterpart: [client/auth-jwt-client.md](../client/auth-jwt-client.md)
- Stack guides: [backend-core.md](../../stacks/backend-core.md), [backend-ktor.md](../../stacks/backend-ktor.md), [backend-jooby.md](../../stacks/backend-jooby.md)
