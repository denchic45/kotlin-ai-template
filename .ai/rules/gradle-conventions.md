# Gradle & Build-Logic Conventions

All dependency versions and repeated build logic are centralized in the root version catalog and convention plugins.

## 1. Unified Version Catalog

Single source of truth: [gradle/libs.versions.toml](../../gradle/libs.versions.toml).

Key version groups:
- **Toolchain**: Kotlin `2.5.0`, AGP `9.5.3`, KSP `2.3.15`, Shadow `9.6.1`, Java/JVM target `21`.
- **Android SDK**: `compileSdk = 37`, `minSdk = 24`, `targetSdk = 37`.
- **Core libs**: `kotlinx-coroutines` `1.11.0`, `kotlinx-serialization` `1.13.0`, `kotlinx-datetime` `0.9.1`, Arrow `2.4.0`, Koin `4.2.2`.
- **Backend**: Ktor `3.6.3`, Exposed `1.6.2`, Jooby `4.6.0`, PostgreSQL `42.7.8`, H2 `2.3.232`, HikariCP `7.0.2`, `java-jwt` `4.5.2`, Typesafe Config `1.4.3`, Logback `1.5.37`, `kotlin-logging` `8.0.4`.
- **Client**: Compose Multiplatform `1.13.0`, Navigation 3 `1.1.1`, Material 3 Adaptive `1.3.0-beta02`, Coil 3 `3.5.0`, Room 3 `3.0.3`, DataStore `1.2.1`, Kermit `2.1.0`, Okio `3.18.1`, Tink `1.23.0`.
- **Testing**: `junit4` (`4.13.2`) and `junit-jupiter` (`6.1.3`) are strictly separated.
- **Plugin classpath entries**: `gradle-*-plugin` aliases for `build-logic`.

### Rules
- Never hardcode dependency versions inside module `build.gradle.kts` files.
- Always declare new dependencies in `gradle/libs.versions.toml` first and reference via `libs.*`.
- Keep composite build links to shared contracts via `includeBuild("../common")`.

## 2. Convention Plugins (`templates/build-logic/`)

Build-logic runs on Gradle `9.9.4` and provides 6 plugins registered in [templates/build-logic/build.gradle.kts](../../templates/build-logic/build.gradle.kts):

| Plugin ID | Class | Purpose |
| :--- | :--- | :--- |
| `template.kotlin.jvm` | `KotlinJvmConventionPlugin` | Base JVM module with Java 21 toolchain & shared compiler args |
| `template.backend.core` | `BackendCoreConventionPlugin` | Pure backend `:core` module (JVM + Serialization) |
| `template.backend.app` | `BackendAppConventionPlugin` | Runnable backend app (JVM + Serialization + `application` + Shadow JAR) |
| `template.kmp.library` | `KmpLibraryConventionPlugin` | KMP library with shared compiler args and targets |
| `template.kmp.compose` | `KmpComposeConventionPlugin` | KMP library + `androidLibrary` (`KotlinMultiplatformAndroidLibraryTarget`) + Compose Multiplatform + Compose Compiler |
| `template.android.application` | `AndroidApplicationConventionPlugin` | Android-only app (`com.android.application` + Compose Compiler + Java/JVM 21 + SDK versions from catalog) |

Shared helpers live in [ConventionUtils.kt](../../templates/build-logic/src/main/kotlin/com/denchic45/template/buildlogic/ConventionUtils.kt):
- `Project.libs`: typed access to `libs` `VersionCatalog`.
- `VersionCatalog.versionInt(alias)`: reads integer versions such as `android-compileSdk`.
- `sharedCompilerArgs`: currently `listOf("-Xcontext-parameters", "-Xexplicit-backing-fields")`.
- `configureJava21Toolchain()` and `defaultJvmTarget = JvmTarget.JVM_21`.

## 3. AGP 9.x & Kotlin 2.5.0 Notes
- In `KmpComposeConventionPlugin`, configure `androidLibrary` via `com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget` (not `KotlinMultiplatformAndroidLibraryExtension`) so `compilerOptions.jvmTarget` is available.
- Keep `override fun apply(target: Project)` returning `Unit` explicitly (`with(target) { ... }` block, not `= with(target) { ... }`).
- **Migration note**: `-Xcontext-parameters` and `-Xexplicit-backing-fields` produce redundancy warnings on Kotlin 2.4+. When migrating modules to Kotlin `2.5.0`, remove redundant flags from `sharedCompilerArgs` and module scripts.

## 4. Verification
After any change to `templates/build-logic/` or `gradle/libs.versions.toml`, run:
```bash
cd templates/build-logic && ./gradlew check
```
This compiles all plugins and runs `:validatePlugins`.
