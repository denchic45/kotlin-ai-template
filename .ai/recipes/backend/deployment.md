# Recipe: Backend Deployment, Docker & CI

Container packaging, required production environment variables, health checks, and CI pipeline for Ktor and Jooby backends.

## 1. Local Development
From the **generated project root**:

```bash
# 1. Create local env file from template
cp .env.example .env

# 2. Start PostgreSQL
docker compose up -d

# 3. Export .env variables into your shell (or load via IDE Run Configuration)
set -a && source .env && set +a

# 4. Run backend (Flyway runs automatically when DATABASE_MIGRATE_ON_START=true)
# Ktor:
cd backend-ktor && ./gradlew run

# Jooby:
cd backend-jooby && ./gradlew run

# 5. Verify readiness (returns 200 OK when DB is reachable)
curl http://localhost:8080/health/ready
```

Stop the local database with `docker compose down` (add `-v` to wipe the volume).

## 2. Docker Build & Run
Run `docker build` from the **generated project root** (so `gradle/`, `build-logic/`, `common/`, and `backend-core/` are inside the build context):

```bash
# Ktor
docker build -f backend-ktor/Dockerfile -t app-backend:latest .

# Jooby
docker build -f backend-jooby/Dockerfile -t app-backend:latest .

# Run with env file
docker run --rm -p 8080:8080 --env-file .env app-backend:latest
```
Both Dockerfiles:
- use a multi-stage build (`eclipse-temurin:21-jdk-alpine` → `eclipse-temurin:21-jre-alpine`);
- run as a non-root user (`app`);
- declare a `HEALTHCHECK` against `GET /health/live`.

## 3. Required Production Environment Variables
| Variable | Notes |
| :--- | :--- |
| `APP_ENV` | Set to `prod` / `production` (enables fail-fast `JWT_SECRET` check) |
| `JWT_SECRET` | Strong random secret (≥ 32 chars; never a default placeholder) |
| `JWT_AUDIENCE` | Expected JWT audience |
| `DATABASE_URL` | PostgreSQL JDBC URL (e.g., `jdbc:postgresql://postgres:5432/app_db`) |
| `DATABASE_USER` | Database user |
| `DATABASE_PASSWORD` | Database password |
| `DATABASE_MAX_POOL_SIZE` | Optional HikariCP pool size (default `10`) |
| `DATABASE_CONNECTION_TIMEOUT_MS` | Optional HikariCP timeout in ms (default `30000`) |
| `DATABASE_MIGRATE_ON_START` | `true` for single-instance; set `false` when running Flyway in a separate CI/CD step |
| `PORT` | HTTP port (default `8080`) |
| `LOG_LEVEL` | Logback root level (default `INFO`) |

## 4. Health Checks
- `GET /health/live` — liveness probe (`200 OK`, no DB call).
- `GET /health/ready` — readiness probe (`200 OK` when `DataSource.connection.isValid(2)` succeeds, `503 Service Unavailable` otherwise).
- `GET /health` — simple compatibility endpoint (`200 OK`).

## 5. GitHub Actions CI
Generated projects include `.github/workflows/ci.yml`:
1. `check` — `./gradlew check` (fast unit/route tests using H2 + Flyway, no Docker required).
2. `integration` — `./gradlew integrationTest` in `backend-core` (real PostgreSQL via Testcontainers + Flyway).

## 6. References
- Database & migrations: [db-migrations.md](db-migrations.md)
- Logging & `X-Request-Id`: [logging.md](../../rules/logging.md)
- Security & rate limiting: [auth-jwt.md](auth-jwt.md)
