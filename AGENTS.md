# Kotlin AI Template — Agent Guide

Modular Kotlin project factory for AI agents. Use this file as the root router: read only the rules, stack guide, and recipe relevant to your task.

## Repository Map

| Path | Status | Purpose |
| :--- | :--- | :--- |
| [gradle/libs.versions.toml](gradle/libs.versions.toml) | active | Unified Gradle version catalog (Kotlin 2.5.0, AGP 9.5.3, Ktor 3.6.3, Exposed 1.6.2, Jooby 4.6.0, Compose 1.13.0) |
| [templates/build-logic/](templates/build-logic/) | active | Convention Plugins (`template.*`) on Gradle 9.9.4 |
| `templates/common/`, `templates/backend-core/`, `templates/backend-ktor/`, `templates/backend-jooby/` | active | Standalone backend & contract skeletons |
| `templates/kmp-app/`, `templates/android-only/` | active | Thin client project skeletons |
| `.ai/rules/` | active | Cross-stack engineering rules |
| `.ai/stacks/` | active | Platform-specific guides for all 5 stacks |
| `.ai/recipes/` | active | Compact architecture & feature recipes |
| [components/INDEX.md](components/INDEX.md) | active | Compilable copy-paste building blocks across 6 modules |
| [scripts/init.sh](scripts/init.sh) | active | Project scaffolding script (6 stacks) |
| `samples/notes-fullstack/` | reference | Full-stack reference implementation (do not link from `.ai/` docs) |
| `tasks/` | active | Lean Kanban board (`board.base`, `global/`, `board/`) |

## Routing Table

### Universal Rules (Read as Needed)
| When | Read |
| :--- | :--- |
| Writing Kotlin code, error handling, naming, compiler flags | [.ai/rules/kotlin-style.md](.ai/rules/kotlin-style.md) |
| Creating modules, packages, DTOs, mappers, features | [.ai/rules/package-structure.md](.ai/rules/package-structure.md) |
| Editing Gradle scripts, versions, or convention plugins | [.ai/rules/gradle-conventions.md](.ai/rules/gradle-conventions.md) |
| Building ViewModels, screen state, delegates, validation | [.ai/rules/viewmodel.md](.ai/rules/viewmodel.md) |
| Adding or configuring logging (client or backend) | [.ai/rules/logging.md](.ai/rules/logging.md) |
| Writing or running unit/API tests | [.ai/rules/testing.md](.ai/rules/testing.md) |

### Stack Guides (Pick the Target Stack)
| Stack | Read |
| :--- | :--- |
| Kotlin Multiplatform (Android + Desktop + iOS) | [.ai/stacks/kmp.md](.ai/stacks/kmp.md) |
| Android-only Jetpack Compose app | [.ai/stacks/android-only.md](.ai/stacks/android-only.md) |
| Backend core (`:core` — Exposed, Koin, Transactions) | [.ai/stacks/backend-core.md](.ai/stacks/backend-core.md) |
| Backend HTTP adapter (Ktor + OpenAPI) | [.ai/stacks/backend-ktor.md](.ai/stacks/backend-ktor.md) |
| Backend HTTP adapter (Jooby + Kooby) | [.ai/stacks/backend-jooby.md](.ai/stacks/backend-jooby.md) |

### Architecture Recipes
| Topic | Read |
| :--- | :--- |
| End-to-end error chain (`ApiError` → `UiError`) | [.ai/recipes/universal/error-handling.md](.ai/recipes/universal/error-handling.md) |
| Creating a new project from this template | [.ai/recipes/universal/new-project-guide.md](.ai/recipes/universal/new-project-guide.md) |
| Migrating an existing project to this architecture | [.ai/recipes/universal/migration-guide.md](.ai/recipes/universal/migration-guide.md) |
| Client data: offline-only / online-only | [.ai/recipes/client/data-offline-only.md](.ai/recipes/client/data-offline-only.md), [.ai/recipes/client/data-online-only.md](.ai/recipes/client/data-online-only.md) |
| Client data: cached-read / offline-first sync | [.ai/recipes/client/data-cached-read.md](.ai/recipes/client/data-cached-read.md), [.ai/recipes/client/data-offline-first-sync.md](.ai/recipes/client/data-offline-first-sync.md) |
| Client JWT auth & pagination | [.ai/recipes/client/auth-jwt-client.md](.ai/recipes/client/auth-jwt-client.md), [.ai/recipes/client/pagination.md](.ai/recipes/client/pagination.md) |
| Client media picking & camera capture | [.ai/recipes/client/media-and-camera.md](.ai/recipes/client/media-and-camera.md) |
| Backend: CRUD vs Service, JWT auth, OpenAPI (Ktor & Jooby), DB migrations | [.ai/recipes/backend/crud-simple-vs-service.md](.ai/recipes/backend/crud-simple-vs-service.md), [.ai/recipes/backend/auth-jwt.md](.ai/recipes/backend/auth-jwt.md), [.ai/recipes/backend/ktor-openapi.md](.ai/recipes/backend/ktor-openapi.md), [.ai/recipes/backend/jooby-openapi.md](.ai/recipes/backend/jooby-openapi.md), [.ai/recipes/backend/db-migrations.md](.ai/recipes/backend/db-migrations.md) |
| Backend: Pagination, validation, file storage, deployment | [.ai/recipes/backend/pagination.md](.ai/recipes/backend/pagination.md), [.ai/recipes/backend/validation.md](.ai/recipes/backend/validation.md), [.ai/recipes/backend/file-storage.md](.ai/recipes/backend/file-storage.md), [.ai/recipes/backend/deployment.md](.ai/recipes/backend/deployment.md) |

## Core Invariants
1. **Shared contracts**: API DTOs, value-IDs, `ApiError`, and client/server API interfaces live in `common/src/commonMain`.
2. **Typed errors with Arrow**: Use `Either` / `Raise<ApiError>` on backend and `RequestResult` / `Ior` on client; avoid raw `try-catch` for expected failures.
3. **No `material-icons-extended`**: Always add only needed vector drawables as `ic_<name>.xml`.
4. **Client ViewModels**: Keep pure Kotlin (no Android `Context` or Compose runtime), use `on<Action>` handlers, and compose delegates (`ErrorHandler`, `LoadingHandler`, `RefreshHandler`, `EventHandler`).
5. **Backend boundaries**: Keep Exposed DAO free of `Raise`; put `Raise<ApiError>` lookups in `*EntityExt.kt`; return DTOs/Responses from repositories, never `*Entity`.
6. **Build config**: Centralize versions in `gradle/libs.versions.toml` and reuse `templates/build-logic/` plugins.

## Scaffolding New Projects (`scripts/init.sh`)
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

## Verification Quick Commands
```bash
./scripts/verify-all.sh
./scripts/verify-all.sh --skip-smoke --skip-samples
```

## Task Management (Lean Kanban via CLI)
- **Opt-in**: Use the task manager only when explicitly requested by the user. Execute ordinary requests directly in code.
- **CLI first**: Perform all board, card, and archive operations via `python3 ~/.gemini/config/skills/task-manager/scripts/task.py`. Never edit checkboxes or move card files manually.
- **Flat board**: All active cards live in `tasks/board/` with `status: todo | review | done` in YAML frontmatter.
- **Clean names**: Keep `T-XXX` and `G-XX` IDs only in frontmatter `id:`; do not prefix filenames or Markdown headings.
- **Tags**: Use `--tags "common, backend, kmp-app, ..."` to label affected layers.
- **Board view**: `tasks/board.base` is managed natively by Obsidian Bases; do not edit manually.
- **Commits**: `1 card = 1 commit` only after user approval (`approve`). Do not commit on `finish` (`review`). (Note: git is currently disabled in this workspace.)
- **Archive isolation**: Do not read `tasks/completed/` or `tasks/BACKLOG.md` unless explicitly asked.
- **Pipelining**: When the user approves a task and asks for the next, chain `approve` → implement → verify → `finish` in one turn.
