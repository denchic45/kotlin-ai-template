# Recipe: Creating a New Project from This Template

End-to-end AI workflow for scaffolding a greenfield project with `scripts/init.sh`, running a short structured intake, and pulling **only** the needed building blocks from `components/`.

## 1. Core Principle: Thin Scaffold First, Selective Features Second

- `scripts/init.sh` stays minimal and deterministic: it copies the chosen skeleton, `build-logic/`, `gradle/libs.versions.toml`, and matching `.ai/` docs, then renames packages and generates a starter `AGENTS.md`.
- Optional features (auth, offline sync, pagination, files, media/camera, OpenAPI, Flyway, Docker) are **pulled selectively** from [components/INDEX.md](../../../components/INDEX.md) after scaffolding — never baked into `init.sh` flags.

---

## 2. Pre-Generation Intake (Ask Once Before Scaffolding)

Before running `scripts/init.sh`, collect these answers in one short turn:

1. **Stack**: `kmp-app` | `android-only` | `backend-ktor` | `backend-jooby` | `fullstack-ktor` | `fullstack-jooby`
2. **Identity & location**: `<target-dir>`, `--package <base.package>`, `--name <AppName>`
3. **Client data mode** *(if client is included)*: `offline-only` | `online-only` | `cached-read` | `offline-first-sync`
4. **Authentication**: none | JWT (`access + refresh`)
5. **Optional capabilities**:
   - Client: pagination, dialogs, local files, file upload/download, media & camera capture, form validation
   - Backend: OpenAPI/Swagger, Flyway DB migrations, pagination & filters, request validation, file storage, audit/soft-delete, periodic jobs, external HTTP client
6. **Infra / delivery**: Docker / `docker-compose`, CI workflow
7. **First feature**: keep starter `HomeScreen` / `/health` only, or immediately implement the first domain slice

### Optional `project-spec.yaml`
Save the intake answers in `<target>/.ai/project-spec.yaml` so future agent sessions keep the chosen architecture explicit:

```yaml
stack: fullstack-ktor          # kmp-app | android-only | backend-ktor | backend-jooby | fullstack-ktor | fullstack-jooby
package: com.example.myapp
name: MyApp
client:
  data_mode: offline-first-sync # offline-only | online-only | cached-read | offline-first-sync
  features: [auth, pagination, validator]
backend:
  features: [auth, openapi, flyway, pagination, validation]
infra: [docker, ci]
```

---

## 3. Step-by-Step Creation Workflow

### Step 1: Scaffold the Thin Skeleton
```bash
# Client apps
./scripts/init.sh kmp-app ../my-app --package com.example.myapp --name MyApp
./scripts/init.sh android-only ../my-android --package com.example.myapp --name MyApp

# Backends
./scripts/init.sh backend-ktor ../my-api --package com.example.myapi --name MyApi
./scripts/init.sh backend-jooby ../my-api --package com.example.myapi --name MyApi

# Full-stack (common + backend-core + backend + kmp-app)
./scripts/init.sh fullstack-ktor ../my-fullstack --package com.example.myapp --name MyApp
./scripts/init.sh fullstack-jooby ../my-fullstack --package com.example.myapp --name MyApp
```

### Step 2: Pull Only Selected Components
For each chosen feature in the matrix below:
1. Check the component entry in [components/INDEX.md](../../../components/INDEX.md) and its linked doc in `components/docs/` if present.
2. Read the `@component` manifest header at the top of each source file:
   - `@targets`: confirm compatibility with the target stack.
   - `@requires`: add listed dependencies/bundles to the target `build.gradle.kts` (versions are already in `gradle/libs.versions.toml`).
   - `@dependsOn`: pull prerequisite components first.
3. Copy the files into `<target.base.package>.core.*` (or the matching feature package) and rename package declarations and imports.

### Step 3: Wire & Verify
1. Wire new components into Koin modules, routing/plugins, Room/Exposed tables, or Flyway migrations following the linked recipe.
2. Run the verification command printed by `scripts/init.sh` (and listed in the generated `<target>/AGENTS.md`).
3. If `project-spec.yaml` includes a first domain slice, implement it vertical-slice by vertical-slice and re-verify compilation/tests.

---

## 4. Feature → Components → Recipe Matrix

### Client Features
| Feature | Components (`components/`) | Recipe |
| :--- | :--- | :--- |
| `offline-only` | `validator`, `collections-datetime-ext`, `arrow-ior-ext` *(as needed)* | [data-offline-only.md](../client/data-offline-only.md) |
| `online-only` | `network-bound-resource` | [data-online-only.md](../client/data-online-only.md) |
| `cached-read` | `network-bound-resource`, `cacheable-resource-ui`, `pull-to-refresh` | [data-cached-read.md](../client/data-cached-read.md) |
| `offline-first-sync` | `network-bound-resource`, `offline-sync`, `cacheable-resource-ui`, `pull-to-refresh` | [data-offline-first-sync.md](../client/data-offline-first-sync.md) |
| `auth` (JWT) | `secure-crypto-datastore` *(note: replace `IosCryptoManager` stub before iOS prod)* | [auth-jwt-client.md](../client/auth-jwt-client.md) |
| `pagination` | `paginator`, `paginator-ui`, `pull-to-refresh` | [pagination.md](../client/pagination.md) |
| `media-and-camera` | `permissions`, `camera-capture`, `local-file-storage`, `ktor-file-transfer`, `overlay-image-viewer` | [media-and-camera.md](../client/media-and-camera.md) |
| UI helpers | `dialogs`, `screen-snackbar`, `platform-ui-utils`, `datetime-formatting-compose` | — |

### Backend Features
| Feature | Components (`components/`) | Recipe |
| :--- | :--- | :--- |
| CRUD / Service | `exposed-extensions`, `exposed-query-filters`, `sql-error-mapping`, `audit-soft-delete` *(opt-in)* | [crud-simple-vs-service.md](../backend/crud-simple-vs-service.md) |
| `auth` (JWT) | `jwt-auth-core`, `password-hasher`, `jooby-auth-filter` *(Jooby)* | [auth-jwt.md](../backend/auth-jwt.md) |
| `openapi` | `ktor-openapi` *(Ktor)* | [ktor-openapi.md](../backend/ktor-openapi.md) / [jooby-openapi.md](../backend/jooby-openapi.md) |
| `flyway` / DB | `flyway-migrations`, `postgres-test-database` | [db-migrations.md](../backend/db-migrations.md) |
| `pagination` | `exposed-pagination`, `exposed-query-filters`, `ktor-params` / `jooby-params` | [pagination.md](../backend/pagination.md) |
| `validation` | `request-validation` | [validation.md](../backend/validation.md) |
| `file-storage` | `file-storage`, `ktor-multipart` / `jooby-multipart` | [file-storage.md](../backend/file-storage.md) |
| Jobs / HTTP | `periodic-job-runner`, `external-http-client` | — |
| Testing | `ktor-test-harness` *(Ktor)*, `jooby-test-harness` *(Jooby)*, `postgres-test-database` | [testing.md](../../rules/testing.md) |
| `docker` / CI | — | [deployment.md](../backend/deployment.md) |

---

## 5. Anti-Patterns
- **Do not** skip the intake for ambiguous greenfield requests and silently pull Room, Sync, Tink, or Flyway "just in case".
- **Do not** copy the entire `components/` directory into the generated project.
- **Do not** add combinatorial feature flags to `scripts/init.sh`; keep scaffolding thin and compose features through `@component` manifests.
- **Do not** forget to verify the generated project builds after wiring pulled components.
