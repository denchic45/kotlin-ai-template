# Stack Guide: Kotlin Multiplatform (`kmp`)

Guide for multiplatform Compose apps targeting **Android**, **Desktop (JVM)**, and **iOS** with shared logic and UI in `shared/src/commonMain`.

See also: [viewmodel.md](../rules/viewmodel.md), [package-structure.md](../rules/package-structure.md), [logging.md](../rules/logging.md), [gradle-conventions.md](../rules/gradle-conventions.md).

## 1. Module Layout & Targets

- `shared/`: KMP library (`template.kmp.compose` plugin) containing UI, ViewModels, navigation, data layer, and resources.
  - Targets: `androidLibrary` (`compileSdk 37`, `minSdk 24`, JVM 21), `jvm()`, `iosArm64()`, `iosSimulatorArm64()` (static framework `Shared`).
- `androidApp/`: Android entry point (`TemplateApp`, `MainActivity`).
- `desktopApp/`: Desktop entry point (`main.kt`).
- `iosApp/`: Xcode/Swift wrapper calling `MainViewController()`.
- `common/`: composite build (`includeBuild("../common")`) with shared DTOs, `ApiError`, and Ktor API clients.

## 2. Compose Multiplatform Resources (`composeResources`)

Store all shared resources in `shared/src/commonMain/composeResources/`:
```text
composeResources/
├── drawable/   # ic_<name>.xml (vector), img_<name>.png/webp, bg_<name>.xml
├── values/     # strings.xml (English default)
├── values-ru/  # strings.xml (Russian locale, mirrored keys)
└── font/       # <family>_<weight>.ttf
```

### Localization Rules
- Keep **English** as the default locale in `values/strings.xml`, and add translations in `values-<lang>/strings.xml` (e.g., `values-ru/strings.xml`) with mirrored keys.
- Avoid hardcoded user-facing strings in `Text(...)`, `label = ...`, `placeholder = ...`, `contentDescription = ...`, `UiText.Dynamic(...)`, and default parameters (`: String = "..."`).

Configure the generated `Res` package in `shared/build.gradle.kts`:
```kotlin
compose.resources {
    publicResClass = false
    packageOfResClass = "<base>.resources"
    generateResClass = auto
}
```

### Naming & Punctuation Rules
| Segment | Options / Pattern | Examples |
| :--- | :--- | :--- |
| `<scope>` | `common_`, `<feature>_` | `common_`, `auth_`, `notes_` |
| `<category>` | `error_`, `nav_`, `action_`, `loading_`, `datetime_`, `<field>_` | `common_error_...`, `auth_action_login`, `auth_email_...` |
| `<type/role>` | `_title`, `_msg`, `_label`, `_placeholder`, `_error_<rule>` | `_error_no_connection_title`, `_error_no_connection_msg`, `_email_error_empty` |

- **No trailing period** on titles, button labels, tooltips, or single-sentence errors. Use periods only for multi-sentence messages.
- **Keep `_title` and `_msg` separate**: never reuse a `_title` string as an error body.
- **Drawables**: strict lowercase `snake_case` with `ic_` / `img_` / `bg_` prefix.
- **Fonts**: `<family>_<weight>.ttf` (e.g., `inter_regular.ttf`, `inter_bold.ttf`).
- **Forbidden**: never add `androidx.compose.material:material-icons-extended` (adds ~15–20 MB and slows builds). Add only the needed Material Symbols XML icons under `drawable/ic_<name>.xml`.

Quick checklist when adding resources:
1. Icon placed as `composeResources/drawable/ic_<name>.xml`.
2. String follows `<scope>_<category>_[<element>_]<type>` (with both `_title` and `_msg` for dialogs).
3. ViewModels expose `UiText` / `UiImage`, never raw `stringResource()`.
4. No trailing period on single-sentence errors or labels.

## 3. Decoupled UI Models (`UiText` & `UiImage`)

Never call `stringResource()` or `painterResource()` inside ViewModels or mappers. Expose lightweight wrappers instead:

```kotlin
sealed interface UiText {
    data class Dynamic(val value: String) : UiText
    data class Resource(val res: StringResource, val args: List<Any> = emptyList()) : UiText {
        constructor(res: StringResource, vararg formatArgs: Any) : this(res, formatArgs.toList())
    }
    data class Plural(val res: PluralStringResource, val quantity: Int, val args: List<Any> = emptyList()) : UiText
}

sealed interface UiImage {
    data class Resource(val res: DrawableResource) : UiImage
    data class Named(val name: String) : UiImage
}
```
Resolve them at the Compose UI boundary via `getStringResource()` / `getString()` and `rememberPainter()`.

## 4. Navigation 3 & `Router`

Navigation runs entirely in `commonMain` through a Koin-injected `Router` (`single { Router(initialTab = Splash) }`).

### Destination Hierarchy
Every destination must be `@Serializable` and implement `Destination` (extending `androidx.navigation3.runtime.NavKey`):
- `TopLevelRoute`: root tab with its own preserved backstack (`Splash`, `Home`, `Auth`).
- `NavDestination` / `Destination`: standard full-screen route (`NoteEditor(val noteId: NoteId? = null)`).
- `Modal`: overlay rendered above `NavDisplay` with exit animation via `ExitController` (`Confirmation`, `OverlayImages`).

### Backstack & Result Passing

| Operation | Behavior |
| :--- | :--- |
| `router.push(dest)` | Pushes onto the current tab's backstack |
| `router.pushNew(dest)` | Pushes only if not already on top (prevents double-tap duplicates) |
| `router.pop()` | Pops the topmost destination |
| `router.popTo(index)` | Pops down to the given stack index |
| `router.popWhile { pred }` | Pops while predicate holds |
| `router.bringToFront(dest)` | Moves existing destination to top or pushes it |
| `router.replaceCurrent(dest)` | Replaces the top destination |
| `router.replaceAll(vararg dests)` | Clears current stack and sets new destinations |
| `router.switchTab(tab)` | Switches tab (re-selecting active tab emits `scrollToTopEvent`) |
| `router.push(tab, dest)` / `pop(tab)` / … | Targeted operations on a specific `KClass<out TopLevelRoute>` |

- Typed async results (`sealed interface NavigationResult`, `@Serializable`):
  - Child sends via `router.sendResult(result)` or `router.popWithResult(result)`.
  - Parent suspends via `val result = router.receiveResult<T>()` (automatically cancelled and returns `null` if dismissed).

#### Example: Opening a `Destination` and Awaiting a Result
```kotlin
// 1. Declare destination and result
@Serializable
data class ItemPicker(val selectedId: ItemId? = null) : Destination

@Serializable
data class ItemSelectedResult(val itemId: ItemId) : NavigationResult

// 2. Parent ViewModel: open destination and await result
fun onPickItemClick() {
    router.pushNew(ItemPicker(selectedId = _uiState.value.selectedId))
    viewModelScope.launch {
        val result = router.receiveResult<ItemSelectedResult>() ?: return@launch
        _uiState.update { it.copy(selectedId = result.itemId) }
    }
}

// 3. Child ViewModel: return result and close
fun onItemSelected(itemId: ItemId) {
    router.popWithResult(ItemSelectedResult(itemId))
}
```

> Use `router.sendResult(result)` instead of `popWithResult(...)` when the child screen or modal should remain open after emitting a value.

> **Important (`Modal` overlay `ViewModelStore` isolation):** If your `AppNavDisplay` renders `Modal` overlays outside `NavDisplay`, `rememberViewModelStoreNavEntryDecorator()` is **not** applied to them — `koinViewModel()` would otherwise attach to the root Activity/Window `ViewModelStore` and reuse stale state forever. Give every retained overlay its own `ViewModelStoreOwner` (provided via `LocalViewModelStoreOwner`) and call `overlay.viewModelStore.clear()` inside `DisposableEffect(overlay) { onDispose { ... } }`. Also never call `onDismiss()` (`router.pop()`) **before** starting a `suspend` action that awaits `router.receiveResult(...)` (such as a delete confirmation dialog), because popping cancels `viewModelScope`.

### UI Host (`AppNavDisplay`)
Splits the flattened backstack into:
1. **Base backstack**: routes up to the last non-`Modal` destination rendered by `NavDisplay`.
2. **Active overlays**: `Modal` routes rendered above `NavDisplay` with animated exit via `ExitController`.

```kotlin
NavDisplay(
    backStack = baseBackStack,
    onBack = onBack,
    sceneStrategies = listOf(
        SimpleOverlaySceneStrategy(),
        rememberListDetailSceneStrategy(),
        rememberSupportingPaneSceneStrategy()
    ),
    entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator()
    ),
    entryProvider = entryProvider {
        entry<Home> { HomeScreen() }
        entry<ItemDetail> { dest -> ItemDetailScreen(id = dest.id) }
        entry<Confirmation> { dest -> ConfirmationDialog(dest.title, dest.text) }
    }
)
```

## 5. Offline-First & Data Wrappers

- **`Resource<T>`**: async request state for one-shot loads.
- **`CacheableResource<T>`**: offline-first state backed by Room 3 + `Flow<Ior<Failure, T>>` from `NetworkBoundResource`.
- **`Paginator<T>`**: paged list state (`Loading`, `Content` with `appendState`).
- **`OfflineEntityHandler` / `SyncManager`**: background sync queue for offline mutations.
- **Storage**: Room 3 Multiplatform (`AppDatabase` + DAOs) and AndroidX DataStore (`PreferencesDataStore` + typed `DataStore<AuthSettings>`).

## 6. `expect` / `actual` Rules

Keep platform contracts minimal and put business logic in `commonMain`. Typical platform boundaries:
- `AppDatabase` constructor (Room KMP)
- `AppLifecycleObserver`
- `UrlHandler`
- `ToastManager`
- `SystemUiSync`
- `FullScreenDialog`
- `PermissionHost` (see [components/docs/permissions.md](../../components/docs/permissions.md); for photo/file picking & camera see [media-and-camera.md](../recipes/client/media-and-camera.md))

**Important**: When declaring an `expect` in `commonMain`, provide `actual` declarations for **every enabled target** (`androidMain`, `jvmMain`, `iosMain`)—even if a target only needs a no-op stub. Missing `actual` implementations break target compilation (e.g., `:shared:compileKotlinJvm`).
