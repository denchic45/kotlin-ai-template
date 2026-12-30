# Recipe: Client Cached-Read Feature (Room SSOT)

Show local cache immediately while refreshing from the server in the background — read-only offline support without a mutation queue.

## 1. When to Use
- Catalogs, dashboards, reference lists, or detail views that should render instantly offline.
- Read-heavy features where mutations (if any) require being online.

## 2. What NOT to Add
- `SyncQueueEntity` / `SyncQueueDao`, `OfflineEntityHandler`, or `SyncManager`.
- `NetworkObserver` (only needed to trigger background sync queues).
- `UiError` or `Res.*` inside `:client-data` / repositories — keep `DataFailure` and map in ViewModel.

## 3. Package Structure
```text
common/src/commonMain/<base>/api/<domain>/
├── <Domain>Api.kt
└── model/

<base>/
├── data/
│   ├── database/
│   │   ├── dao/<Domain>Dao.kt    # Flow observeById/observeAll + upsert
│   │   └── entity/<Domain>Entity.kt
│   ├── mapper/<Domain>Mapper.kt
│   └── repository/<Domain>Repository.kt   # observeData / findData -> Flow<Ior<DataFailure, T>>
└── features/<feature>/
    ├── <Feature>Screen.kt        # Uses CacheableResourceContent / CacheableResourceListContent
    └── <Feature>ViewModel.kt     # stateInCacheableResource(viewModelScope, errorMapper)
```

## 4. Components & References
- Caching core: `network-bound-resource` (`observeData`, `findData`, generic `CacheableResource<T, E>`) — [components/docs/resource-wrappers.md](../../../components/docs/resource-wrappers.md)
- UI wrapper: `cacheable-resource-ui` (`components:compose`)
- Error mapping pipeline: [error-handling.md](../universal/error-handling.md)
- Component catalog: [components/INDEX.md](../../../components/INDEX.md)
