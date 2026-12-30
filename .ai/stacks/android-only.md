# Stack Guide: Android-Only (`android-only`)

Guide for single-platform Android Jetpack Compose apps without Desktop or iOS targets.

See also: [viewmodel.md](../rules/viewmodel.md), [package-structure.md](../rules/package-structure.md), [logging.md](../rules/logging.md), [gradle-conventions.md](../rules/gradle-conventions.md).

## 1. When to Choose Android-Only vs KMP

Choose `android-only` when the app has no JVM Desktop or iOS requirements and wants direct access to Android SDK APIs without `expect`/`actual` boilerplate.

## 2. Differences from KMP

| Area | KMP (`kmp`) | Android-Only (`android-only`) |
| :--- | :--- | :--- |
| Module layout | `shared/` + `androidApp/` + `desktopApp/` + `iosApp/` | Single `app/` module (+ optional `common/` composite build) |
| Convention plugin | `template.kmp.compose` | `template.android.application` |
| Targets | Android, JVM, iOS | Android only (`compileSdk 37`, `minSdk 24`, `targetSdk 37`, Java/JVM 21) |
| Resources | `composeResources` (`Res.*`) | Standard Android `app/src/main/res/` (`R.string.*`, `R.drawable.*`) |
| Platform APIs | `expect`/`actual` | Direct Android APIs (still injected behind interfaces in ViewModels) |
| Room setup | Room KMP + `expect`/`actual` `AppDatabaseConstructor` | Standard Room Android builder with `ApplicationContext` |

## 3. Gradle Configuration

Apply the convention plugin in `app/build.gradle.kts`:
```kotlin
plugins {
    alias(libs.plugins.template.android.application) // or id("template.android.application")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}
```
The plugin configures `com.android.application`, Compose Compiler, Java/Kotlin JVM target `21`, SDK versions from `gradle/libs.versions.toml`, and packaging excludes (`/META-INF/{AL2.0,LGPL2.1}`).

## 4. Resources & Presentation Wrappers

Keep the same naming and anti-pattern rules as KMP:
- String keys: `<scope>_<category/feature>_[<element>_]<type/role>` in `res/values/strings.xml` (no trailing period on single sentences; separate `_title` and `_msg`).
- Drawables: `ic_<name>.xml`, `img_<name>`, `bg_<name>` in lowercase `snake_case`.
- **Forbidden**: never add `material-icons-extended`.
- Provide lightweight `UiText` / `UiImage` wrappers backed by `@StringRes Int` and `@DrawableRes Int` so ViewModels never hold `Context` or call `stringResource()` directly.

## 5. Android Lifecycle, Entry Points & DI

- **`Application` class**:
  1. Compute `isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0`.
  2. Call `initLogging(isDebug)` **before** `startKoin`.
  3. Initialize Koin with `androidContext(this@MyApp)` and `logger(KermitKoinLogger(Logger.withTag("koin")))` (do not combine with `androidLogger()`).
- **`MainActivity`**: enable edge-to-edge and host the root Compose tree with `AppEventHandlerHost`, `LoadingHost`, and `NavigationContainer`.
- **Lifecycle collection**: always collect `StateFlow` in Compose with `collectAsStateWithLifecycle()`.
- **App lifecycle**: use `ProcessLifecycleOwner` (`androidx-lifecycle-process`) for foreground/background observers and sync triggers.

## 6. Shared Architecture Rules
Everything else stays identical to KMP:
- Hybrid `core/` / `data/` / `features/` package structure (all mappers in `data/mapper/`).
- ViewModel state modeling (`StateFlow<*UiState>`, per-property `mutableStateOf`, or `CacheableResource`).
- Delegates (`ErrorHandler`, `LoadingHandler`, `RefreshHandler`, `EventHandler`) + `compositeValidator`.
- Navigation 3 `Router` with `@Serializable` destinations and channel-based `NavigationResult` (see the example in [kmp.md](kmp.md#example-opening-a-destination-and-awaiting-a-result)).
- `Resource<T>` / `CacheableResource<T>`, `NetworkBoundResource`, `Paginator`, and `OfflineEntityHandler`.
