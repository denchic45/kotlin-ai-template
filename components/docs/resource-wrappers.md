# NetworkBoundResource & CacheableResource (`network-bound-resource`)

Offline-first networking helpers and UI-agnostic resource wrappers in `components:client-data`.

## 1. Error Boundary (`DataFailure` & `RequestResult`)
- `DataFailure`: `NoConnection`, `Timeout`, `HttpFailure(code, message, rawBody)`, `UnknownFailure(cause)`.
- `RequestResult<T> = Either<DataFailure, T>` (`EmptyRequestResult = RequestResult<Unit>`).
- `safeFetch { ... }` / `safeFetchMapped(mapError) { ... }` / `safeObserve { ... }`: convert thrown network/timeout exceptions into `DataFailure.Left(...)`.

## 2. Caching Helpers (`NetworkBoundResource.kt`)
- `observeData(query, fetch, shouldFetch, waitFetchResult): Flow<Ior<DataFailure, T>>`:
  1. Emits cached data immediately as `Ior.Right(first)` (unless `waitFetchResult = true`).
  2. Runs `safeFetch { fetch() }` when `shouldFetch(first)` is true.
  3. On failure, keeps streaming local data wrapped in `Ior.Both(failure, cached)` so offline content stays visible.
- `findData(query, fetch, shouldFetch): Ior<DataFailure, T>`: one-shot suspending version.

## 3. Generic `CacheableResource<out T, out E>`
Parameterized over both value `T` and error `E` so `:client-data` has **zero** dependency on `UiError` or Compose resources:

```kotlin
sealed interface CacheableResource<out T, out E> {
    data object Loading : CacheableResource<Nothing, Nothing>
    data class Newest<out T>(val value: T) : CacheableResource<T, Nothing>
    data class Failed<out E>(val error: E) : CacheableResource<Nothing, E>
    data class Cached<out T, out E>(val error: E, val value: T) : CacheableResource<T, E>
}
```

### Mapping `DataFailure → UiError` in the ViewModel
Keep `DataFailure` inside repositories, and map to `UiError` (which holds `UiText`/`UiImage` — pure data, no Compose runtime) inside the ViewModel:

```kotlin
val projects: StateFlow<CacheableResource<List<Project>, UiError>> = projectRepository
    .observeAll()
    .stateInCacheableResource(
        scope = viewModelScope,
        errorMapper = { failure -> failure.toUiError() }
    )
```

In Compose, simply collect `collectAsStateWithLifecycle()` and resolve `UiText` / `UiImage` via `getStringResource()` / `rememberPainter()`.

## 4. `Resource<T>` vs `CacheableResource<T, E>`

For online-only flows (no local cache), thin app templates provide a 3-state `Resource<T>` (`Loading`, `Success(value)`, `Failed(UiError)`) with `stateInResource(...)` and `ResourceContent` / `CrossfadeResourceContent`.

| Feature | `Resource<T>` | `CacheableResource<T, E>` |
| :--- | :--- | :--- |
| Domain source | `Either<Failure, T>` | `Ior<Failure, T>` |
| States count | 3 (`Loading`, `Success`, `Failed`) | 4 (`Loading`, `Newest`, `Failed`, `Cached`) |
| Offline-first support | No (error discards content) | Yes (keeps cached value visible on sync failure) |
| Error UX | Fullscreen error | Cached content + non-blocking snackbar |
| Typical use case | Search, auth, ephemeral queries | Persisted entities (notes, projects, catalogs) |

### Anti-Patterns
- **Do not** flatten `CacheableResource.Cached` into `Resource.Failed` — it hides valid cached data from offline users.
- **Do not** unpack wrappers into loose `data` / `isLoading` / `error` mutable properties when `ResourceContent` / `CacheableResourceContent` already handle all branches.
