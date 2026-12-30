# ViewModel & State Architecture

ViewModels mediate between the Data Layer (Repositories, DAOs, DataStore, APIs) and the Compose UI Layer. They must remain **100% platform-agnostic** (no Android `Context`, no Compose runtime calls like `stringResource`).

## 1. State Modeling Options

Choose the simplest pattern that fits the screen:

### Option A: Immutable `StateFlow<*UiState>` (Default Standard)
Best for screens combining multiple streams (filters, pagination, flags, drafts).
```kotlin
data class HomeUiState(
    val filter: NoteFilter = NoteFilter(),
    val notes: List<NoteResponse> = emptyList(),
    val isLoading: Boolean = false
)

class HomeViewModel(
    private val noteRepository: NoteRepository,
    private val refreshHandler: RefreshHandler,
    private val errorHandler: ErrorHandler
) : ViewModel(), RefreshHandler by refreshHandler, ErrorHandler by errorHandler {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(filter = it.filter.copy(searchQuery = query)) }
        loadNotes(initial = true)
    }
}
```
Collect in Compose with `collectAsStateWithLifecycle()`. Use `SharingStarted.WhileSubscribed(5000)` when converting upstream flows with `stateIn`.

### Option B: Per-Property `mutableStateOf`
Best for high-frequency editors/forms (rich text, many independent fields) where fine-grained recomposition matters.
```kotlin
class NoteEditorFastViewModel : ViewModel() {
    var title by mutableStateOf(TextFieldValue(""))
        private set
    var isPinned by mutableStateOf(false)
        private set

    fun onTitleChange(newValue: TextFieldValue) {
        title = newValue
    }
}
```

### Option C: Direct `Resource` / `CacheableResource` Stream
Best for simple read-only or CRUD screens without local draft forms:
```kotlin
class ProjectsViewModel(
    private val projectRepository: ProjectRepository
) : ViewModel() {
    val projects: StateFlow<CacheableResource<List<Project>, UiError>> =
        projectRepository.observeAll().stateInCacheableResource(viewModelScope) { it.toUiError() }
}
```

### State Modeling Comparison
| Feature | Option A: Immutable `StateFlow` | Option B: Per-Property `mutableStateOf` | Option C: Direct `Resource` |
| :--- | :--- | :--- | :--- |
| Primary use case | Multi-stream screens (filters, paging) | High-frequency input forms/editors | Simple CRUD / read-only views |
| Recomposition scope | Collector node | Single property reader | Managed by `ResourceContent` |
| Thread safety | Thread-safe across coroutines | Compose Snapshot thread-bound | Thread-safe |
| Testing | Turbine / Coroutine test | Compose test rule / Snapshot | Turbine test |

## 2. ViewModel Delegates (Composition over Inheritance)

Never create monolithic `BaseViewModel` classes. Compose only the capabilities a screen needs via Kotlin interface delegation (`by delegate`).

| Delegate | Koin Scope | Responsibility |
| :--- | :--- | :--- |
| `ErrorHandler` | `singleOf(::ErrorHandlerImpl)` | Safe coroutine execution via `launchSafe`, maps `Failure` → `UiError`, coordinates `LoadingHandler` and `EventHandler` |
| `LoadingHandler` | `singleOf(::LoadingHandlerImpl)` | Manages `LoadingState` (`Overlay`, `Dialog`, `Snackbar`) |
| `RefreshHandler` | `factoryOf(::RefreshHandlerImpl)` | Per-screen pull-to-refresh & retry via `Flow<T>.bindToRefresh()`, exposes `isRefreshing` / `isRetrying` |
| `EventHandler` | `singleOf(::EventHandler)` | One-time side-effects via `Channel<UIEvent>(Channel.BUFFERED)` (`Toast`, `Snackbar`, `AlertMessage`) |

### `ErrorHandler.launchSafe`
```kotlin
fun onSaveClick(onSuccess: () -> Unit) {
    launchSafe(loadingMode = LoadingMode.Delayed()) {
        val result = noteRepository.update(noteId, request)
        result.onRight {
            eventHandler.sendEvent(UIEvent.Toast(UiText.Dynamic("Saved")))
            onSuccess()
        }
    }
}
```
- `LoadingMode.Delayed()` (default): shows dialog only if the operation exceeds 5 seconds (prevents flicker).
- `LoadingMode.Instant()`: blocks input immediately (e.g., to prevent double-submit).
- `LoadingMode.None`: no global loader (use when screen has a skeleton/inline progress).
- Pass `failureMapper` or local `handler` only when a screen needs custom inline error rendering.

### `RefreshHandler.bindToRefresh`
```kotlin
_paginator
    .flatMapLatest { it.uiState }
    .bindToRefresh()
    .onEach { /* update _uiState */ }
    .launchIn(viewModelScope)
```
Forward UI pull-to-refresh gestures to `viewModel.onRefresh()` and error retries to `viewModel.onRetry()`.

### `EventHandler` UI Host & Events
Collect events in the root Compose tree via `AppEventHandlerHost` and loading states via `LoadingHost`.
```kotlin
// Toast / Snackbar
eventHandler.sendEvent(UIEvent.Snackbar(UiText.Dynamic("Saved")))

// Confirmation AlertDialog
eventHandler.sendEvent(
    UIEvent.AlertMessage(
        title = UiText.Resource(Res.string.delete_title),
        text = UiText.Resource(Res.string.delete_confirmation_msg),
        confirmAction = UIEvent.Action(UiText.Resource(Res.string.common_action_delete)) {
            deleteItem(id)
        }
    )
)
```

### Interaction Lifecycle (`LoadingMode.Delayed`)
```mermaid
sequenceDiagram
    participant UI as Compose Screen
    participant VM as ViewModel
    participant EH as ErrorHandler
    participant LH as LoadingHandler
    participant EvH as EventHandler

    UI->>VM: onSaveClick()
    VM->>EH: launchSafe(LoadingMode.Delayed)
    EH->>LH: showDelayedLoading(5s)
    alt Fast success (< 5s)
        EH->>LH: hideLoading() (cancels timer)
        VM->>EvH: sendEvent(Snackbar("Saved"))
    else Slow request (> 5s)
        LH-->>UI: Shows LoadingDialog until finished
        EH->>LH: hideLoading()
    else Failure
        EH->>LH: hideLoading()
        EH->>EvH: handleUiError(UiError, onRetry)
    end
```

## 3. Form Validation DSL (`compositeValidator`)

Validate multi-field forms with `compositeValidator` using `Operator.allEach()` (default) so **all** invalid fields emit errors simultaneously instead of short-circuiting.

```kotlin
val formValidator = compositeValidator {
    value(this@SignUpViewModel::email) {
        onResult { isValid -> emailError = if (isValid) null else "Invalid email" }
        check({ it.isNotBlank() && it.isEmail() })
    }
    value(this@SignUpViewModel::password) {
        check({ it.length >= 8 }) { hasMinLength = it }
        check({ it.any(Char::isDigit) }) { hasDigit = it }
    }
}

fun onSignUpClick() {
    formValidator.onValid { submitRegistration() }
}
```

## 4. Naming & Anti-Patterns

| Action Category | Examples |
| :--- | :--- |
| Button / item click | `onSaveClick`, `onItemClick(id)`, `onCreateClick` |
| Input / form change | `onTitleChange(value)`, `onSearchQueryChange(query)` |
| Toggle / switch | `onTogglePin()`, `onSearchExpandToggle(expanded)` |
| Editor history / focus | `onUndo()`, `onRedo()`, `onFocusLost()` |
| Refresh / paging | `onRefresh()`, `onRetry()`, `onLoadNextPage()` |
| Navigation / modals | `onBack()`, `onDismiss()`, `onSelectFilterClick()` |

- Prefix private helpers with imperative verbs (`loadNote`, `syncDraft`, `applyFilter`).
- **Do not** write manual `try-catch` blocks around repository calls in ViewModels — use `launchSafe`.
- **Do not** store one-time events (`showToast: Boolean`) or network error strings in `UiState` — dispatch via `EventHandler`.
- **Do not** pass Android `Context`, Compose `Modifier`, or mutable collections (`ArrayList`/`MutableList`) into ViewModels or `UiState`.
