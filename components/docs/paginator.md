# Windowed Paginator (`paginator`)

Offline-first windowed paginator in `components:client-data` (`com.denchic45.template.components.paginator`). Coordinates reactive local page slices (e.g., Room DAOs) with remote page fetching.

> **Note:** Compose scroll effects and list/grid helpers (`PaginatorEffect`, `PageStatusItem`, `prependItem`, `appendItem`) live in `components:compose` under `com.denchic45.template.components.compose.paginator`.

## Core Types
- `Paginator<T>(pageSize, observeLocalPages, fetchPage)`
- `FetchStrategy`:
  - `NetworkFirstWithFallback` *(default)*: fetches remote; falls back to local cache and surfaces the error on failure.
  - `NetworkFirstGuarded`: fetches remote; does not update active local pages on failure.
  - `StaleWhileRevalidate`: shows local cache immediately and fetches remote in the background.
  - `CacheOnly`: switches active local pages without hitting the network.
- `PaginatorUIState<out T>`: `Loading`, `Error(exception)`, `Content(items, appendState, prependState, error)`.
- `PageState`: `None`, `Loading`, `Error(exception)`.

## Usage

```kotlin
val paginator = Paginator(
    pageSize = 20,
    observeLocalPages = { activePages ->
        dao.observeByPages(activePages, pageSize = 20)
            .map { pageMap -> pageMap.mapValues { (_, rows) -> rows.map { it.toModel() } } }
    },
    fetchPage = { page ->
        val offset = (page - 1) * 20
        val items = safeFetch { api.getList(offset, 20) }.getOrThrow()
        dao.replacePage(offset, offset + 19, items.mapIndexed { i, item -> item.toEntity(offset + i) })
        items.size
    }
)
```

Controls: `restart(page, strategy)`, `refresh()`, `loadNext()`, `loadPrevious()`, `retry()`.
Index helpers: `getGlobalIndex`, `getLocalIndex`, `getPageByGlobalIndex`, `getPageByLocalIndex`.
