# Kotlin AI Template

A modular Kotlin project factory designed for both human developers and AI coding agents. It provides thin compilable project skeletons, a centralized version catalog and Gradle convention plugins, a compilable library of copy-paste components, and a structured `.ai/` documentation layer.

Instead of bundling every library into one bloated template, **every project starts thin** and pulls only the components and architectural patterns it actually needs.

## Repository Structure

| Path | Purpose |
| :--- | :--- |
| [gradle/libs.versions.toml](gradle/libs.versions.toml) | Unified Gradle version catalog shared by templates, components, and build logic |
| [templates/build-logic/](templates/build-logic/) | Reusable Gradle convention plugins (`template.*`) on Gradle 9.9.4 |
| `templates/common/`, `templates/backend-*` | Standalone contract and backend skeletons (Ktor & Jooby) |
| `templates/kmp-app/`, `templates/android-only/` | Thin client skeletons (Compose Multiplatform & Android-only) |
| [components/INDEX.md](components/INDEX.md) | Compilable donor catalog across 6 modules (`:common`, `:client-data`, `:compose`, `:backend-core`, `:backend-ktor`, `:backend-jooby`) |
| `.ai/rules/` | Cross-stack engineering rules (style, packages, ViewModel, Gradle, logging, testing) |
| `.ai/stacks/` | Platform-specific guides for all 5 stacks |
| `.ai/recipes/` | Decision guides and feature recipes (`universal/`, `client/`, `backend/`) |
| [AGENTS.md](AGENTS.md) | Root router for AI agents |
| [scripts/init.sh](scripts/init.sh) | Scaffolding script for 6 project profiles |
| [scripts/verify-all.sh](scripts/verify-all.sh) | End-to-end build, test, and smoke-test runner |
| `samples/notes-fullstack/` | Full-stack reference implementation |

## Supported Stacks

| Profile | Included Modules | Best For |
| :--- | :--- | :--- |
| `kmp-app` | `shared/`, `androidApp/`, `desktopApp/`, `iosApp/` | Multiplatform Compose apps (Android + Desktop + iOS) |
| `android-only` | `app/` | Single-platform Android Jetpack Compose apps |
| `backend-ktor` | `common/`, `backend-core/`, `backend-ktor/` | REST APIs on Ktor with OpenAPI/Swagger |
| `backend-jooby` | `common/`, `backend-core/`, `backend-jooby/` | REST APIs on Jooby (Kooby DSL + Netty) |
| `fullstack-ktor` | `common/`, `backend-core/`, `backend-ktor/`, `kmp-app/` | Shared-contract full-stack with Ktor |
| `fullstack-jooby` | `common/`, `backend-core/`, `backend-jooby/`, `kmp-app/` | Shared-contract full-stack with Jooby |

## Creating a New Project

For the complete AI-assisted workflow — including the **7-question pre-generation intake**, optional `project-spec.yaml`, and the **feature → components → recipe** matrix — see **[.ai/recipes/universal/new-project-guide.md](.ai/recipes/universal/new-project-guide.md)**.

### Quick Commands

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

`scripts/init.sh` copies only the selected skeleton, `build-logic/`, `gradle/libs.versions.toml`, and relevant `.ai/` guides, renames `com.denchic45.template` and project identifiers, and generates a tailored `AGENTS.md` inside the new repository.

### Example AI Prompt (New Project)

> Using `kotlin-ai-template` and `.ai/recipes/universal/new-project-guide.md`, help me create a new project. Ask the intake questions first, then scaffold it with `scripts/init.sh`, pull only the needed components from `components/INDEX.md`, and verify the build.

## Using in an Existing Project (Migration & Maintenance)

Do **not** run `scripts/init.sh` over an existing codebase. Instead, adopt the architecture incrementally:

1. Copy `.ai/rules/`, only the matching `.ai/stacks/*`, and relevant `.ai/recipes/*` into the target repository permanently.
2. Add an adapted `AGENTS.md` with a `Migration Policy` so AI agents follow the target conventions in all new and refactored code.
3. Keep `kotlin-ai-template` open as a read-only donor catalog and pull individual files from [components/INDEX.md](components/INDEX.md) by reading each file's `@component` manifest header (`@targets`, `@requires`, `@dependsOn`).

For the full copy table, Flyway baseline strategy, and slice-by-slice rollout order, see **[.ai/recipes/universal/migration-guide.md](.ai/recipes/universal/migration-guide.md)**.

### Example AI Prompt (Existing Project)

> Adopt the architecture from `kotlin-ai-template` following `.ai/recipes/universal/migration-guide.md`. Copy the matching `.ai/` docs, add a `Migration Policy` to `AGENTS.md`, and migrate `<feature>` using components from `components/INDEX.md` without rewriting unrelated legacy code.

## Core Stack Snapshot

Versions are centralized in [gradle/libs.versions.toml](gradle/libs.versions.toml):

- **Toolchain**: Kotlin `2.5.0`, Gradle `9.9.4`, AGP `9.5.3`, Java `21`, KSP `2.3.15`
- **Shared / FP**: Arrow `2.4.0`, `kotlinx-serialization` `1.13.0`, `kotlinx-datetime` `0.9.1`, `kotlinx-coroutines` `1.11.0`, Koin `4.2.2`
- **Backend**: Ktor `3.6.3`, Jooby `4.6.0`, Exposed `1.6.2`, PostgreSQL, H2, HikariCP, Logback, `kotlin-logging`
- **Client**: Compose Multiplatform `1.13.0`, Navigation 3 `1.1.1`, Room 3 `3.0.3`, DataStore `1.2.1`, Kermit `2.1.0`, Coil 3 `3.5.0`, Tink `1.23.0`

## Key Documentation

- **Agent entry point**: [AGENTS.md](AGENTS.md)
- **New projects**: [.ai/recipes/universal/new-project-guide.md](.ai/recipes/universal/new-project-guide.md)
- **Existing projects / migration**: [.ai/recipes/universal/migration-guide.md](.ai/recipes/universal/migration-guide.md)
- **Error-handling pipeline**: [.ai/recipes/universal/error-handling.md](.ai/recipes/universal/error-handling.md)
- **Package layout**: [.ai/rules/package-structure.md](.ai/rules/package-structure.md)
- **Component catalog**: [components/INDEX.md](components/INDEX.md)

## Verification

Run the full verification suite (convention plugins, all component modules, all templates, reference samples, and `init.sh` smoke tests):

```bash
./scripts/verify-all.sh

# Fast check without samples or smoke tests
./scripts/verify-all.sh --skip-smoke --skip-samples
```
