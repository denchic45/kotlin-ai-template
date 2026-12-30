# Recipe: Migrating an Existing Project to This Architecture

Hybrid migration strategy for adopting `kotlin-ai-template` conventions in an existing project: **copy agent rules (`.ai/` + `AGENTS.md`) into the target repo permanently**, and **pull code from `components/` / `templates/` selectively** as each feature is migrated.

## 1. Core Principle: Rules Live in Target Repo, Code Is Pulled On Demand

| Source in `kotlin-ai-template` | Copy into target project? | How to use |
| :--- | :--- | :--- |
| `.ai/rules/*.md` | **Yes (once, permanently)** | Cross-stack invariants (`kotlin-style.md`, `package-structure.md`, `viewmodel.md`, `gradle-conventions.md`, `logging.md`, `testing.md`). |
| `.ai/stacks/<target>.md` | **Yes (only matching stack)** | E.g. copy `kmp.md` + `backend-core.md` + `backend-ktor.md`; skip unused stacks (`backend-jooby.md`, `android-only.md`, etc.). |
| `.ai/recipes/` (relevant subsets) | **Yes (only matching recipes)** | `universal/error-handling.md` + relevant `client/` and/or `backend/` recipes. |
| `AGENTS.md` | **Yes (adapted to target repo)** | Rewrite paths, module names, verification commands, and add a `Migration Policy` section (see below). |
| `components/` & `components/docs/` | **No — do not copy wholesale** | Use as a read-only donor catalog. Copy individual files into `<base>.core.*` only when a feature needs them. |
| `templates/` | **No — do not copy wholesale** | Reference for infrastructure wiring (`build-logic`, `Dockerfile`, `docker-compose.yml`, `application.conf`, `logback.xml`). |

> Keeping `.ai/` and `AGENTS.md` inside the target repository ensures every future agent session follows the target architecture even when `kotlin-ai-template` is no longer open alongside it.

---

## 2. Copy Table by Target Stack

| Target Stack | `.ai/stacks/` | `.ai/recipes/` |
| :--- | :--- | :--- |
| `kmp-app` | `kmp.md` | `universal/error-handling.md`, `client/*` |
| `android-only` | `android-only.md` | `universal/error-handling.md`, `client/*` |
| `backend-ktor` | `backend-core.md`, `backend-ktor.md` | `universal/error-handling.md`, `backend/*` (skip `jooby-openapi.md`) |
| `backend-jooby` | `backend-core.md`, `backend-jooby.md` | `universal/error-handling.md`, `backend/*` (skip `ktor-openapi.md`) |
| `fullstack-ktor` | `kmp.md`, `backend-core.md`, `backend-ktor.md` | `universal/error-handling.md`, `client/*`, `backend/*` (skip `jooby-openapi.md`) |
| `fullstack-jooby` | `kmp.md`, `backend-core.md`, `backend-jooby.md` | `universal/error-handling.md`, `client/*`, `backend/*` (skip `ktor-openapi.md`) |

Always copy `.ai/rules/*.md` for every stack.

---

## 3. Add a `Migration Policy` Section to the Target `AGENTS.md`

Prevent AI agents from copying legacy patterns found in neighboring files by adding this block to the target project's `AGENTS.md`:

```markdown
## Migration Policy
- Legacy modules/features may not yet match `.ai/` rules.
- All **new code** and any **refactored module/feature** MUST follow `.ai/rules/`, `.ai/stacks/`, and `.ai/recipes/`.
- Do not perform drive-by rewrites of unrelated legacy files unless explicitly asked.
- When a required building block is missing, pull it selectively from the `kotlin-ai-template` donor repo (check `components/INDEX.md` and `@component` headers) instead of inventing a custom variant.
```

---

## 4. How an Agent Pulls a Component from `components/`

Keep `kotlin-ai-template` open as a second workspace (or provide its filesystem path as a read-only donor). For each needed component:

1. Locate the component in [components/INDEX.md](../../../components/INDEX.md) and read its linked doc in `components/docs/` if present.
2. Read the `@component` manifest header at the top of each source file:
   - `@targets`: verify compatibility with the target project's platforms.
   - `@requires`: add only the listed dependencies to the target `gradle/libs.versions.toml` and `build.gradle.kts`.
   - `@dependsOn`: pull required dependency components in order.
3. Copy the source files into `<target.base.package>.core.*` (or the matching feature package) and rename package declarations and imports.
4. Do not copy unused components "just in case" to avoid dead code and bloated dependencies.

---

## 5. Step-by-Step Migration Order

1. **Install agent docs & policy**
   - Copy `.ai/rules/`, matching `.ai/stacks/`, and matching `.ai/recipes/` into the target project.
   - Create/update the target `AGENTS.md` with the routing table, verification commands, and `Migration Policy`.
2. **Align build & versions**
   - Merge required versions/bundles from [gradle/libs.versions.toml](../../../gradle/libs.versions.toml) (e.g., `arrow-core`, `flyway`, `kotlinx-datetime`, `koin`, `ktor`, `exposed`) into the target project's version catalog.
   - Reuse convention plugins from `templates/build-logic/` only if the target project does not already have equivalent build logic.
   - Avoid mixing major upgrades into the initial architecture setup unless planned separately.
3. **Establish the core foundation**
   Before migrating business features, port the minimal cross-cutting primitives:
   - **Shared contract (`common/`):** `ApiError`, `FieldViolation` / `InvalidRequest`, value-IDs, `ApiResult`.
   - **Backend (`:core` + HTTP adapter):** `dbTransaction` / `sql-error-mapping`, `RouteEither`, `RequestValidation`, `flyway-migrations` with **`baselineOnMigrate = true`** to adopt an existing production database safely without destroying data, plus `/health/live`, `/health/ready`, and `X-Request-Id` MDC logging.
   - **Client:** `network-bound-resource` (`DataFailure`, `RequestResult`, `safeFetch`) and pure Kotlin `ViewModel` delegates (`ErrorHandler`, `LoadingHandler`, `RefreshHandler`, `EventHandler`).
4. **Migrate feature by feature (vertical slices)**
   - Pick one domain area (or one screen + its API endpoints) per iteration.
   - Move DTOs/API interfaces into `common/`, enforce `Raise<ApiError>` / `*EntityExt.kt` boundaries on the backend, and adopt `RequestResult` / `UiError` + ViewModel delegates on the client.
   - Pull specialized components only when that slice needs them (e.g., `exposed-pagination`, `ktor-multipart` / `jooby-multipart`, `file-storage`, `offline-sync`, `local-file-storage`, `ktor-file-transfer`, `camera-capture`, `permissions`, `dialogs`).
   - Run the target project's tests/compilation after every slice.

---

## 6. Anti-Patterns
- **Do not** copy the entire `components/` directory or all `templates/` into an existing project.
- **Do not** run `scripts/init.sh` on top of an existing project — it is for scaffolding greenfield projects.
- **Do not** edit already-applied Flyway migrations; use `baselineOnMigrate = true` for existing databases and add new versioned migrations (`V{n}__{description}.sql`) going forward.
- **Do not** leave `AGENTS.md` pointing to paths or Gradle tasks that do not exist in the target project.

## 7. Related References
- Component catalog: [components/INDEX.md](../../../components/INDEX.md)
- Error handling chain: [error-handling.md](error-handling.md)
- Package layout: [package-structure.md](../../rules/package-structure.md)
- Database migrations: [db-migrations.md](../backend/db-migrations.md)
