# Recipe: Client Offline-First Sync Feature

Optimistic local writes queued in Room and synchronized reliably whenever the app is online and in the foreground.

## 1. When to Use
- Apps where users create, edit, or delete data without guaranteed connectivity (notes, tasks, field forms).
- Operations that must survive app restarts and retry on transient network / `5xx` errors.

## 2. What NOT to Add
- Manual `try-catch` retry loops inside ViewModels.
- Uncoordinated parallel sync coroutines (let `SyncManager`'s `Mutex` serialize queue draining).
- Direct references to project-specific `AppDatabase` or `UiError` inside reusable sync infrastructure.

## 3. Package Structure
```text
common/src/commonMain/<base>/api/<domain>/
├── <Domain>Api.kt
└── model/

<base>/
├── data/
│   ├── database/
│   │   ├── dao/{<Domain>Dao.kt, SyncQueueDao.kt}
│   │   └── entity/{<Domain>Entity.kt, SyncQueueEntity.kt}
│   ├── sync/
│   │   ├── OfflineEntityHandler.kt
│   │   ├── SyncManager.kt
│   │   ├── SyncModels.kt         # ActionType, SyncStatus, SyncResult, TransactionRunner
│   │   └── <Domain>OfflineHandler.kt
│   ├── mapper/<Domain>Mapper.kt
│   └── repository/<Domain>Repository.kt
└── features/<feature>/
    ├── <Feature>Screen.kt
    └── <Feature>ViewModel.kt
```

## 4. Room & Deletion Safety Rules
- **Nullable `observeById`**: Always declare `fun observeById(id: ItemId): Flow<ItemEntity?>` in Room DAOs and apply `.filterNotNull()` in the repository. Returning a non-null `Flow<ItemEntity>` crashes with `"The query result was empty"` if the item is deleted while an editor screen is observing it.
- **Explicit Soft-Delete vs Hard-Delete**: Keep these operations distinct across both client and backend:
  - `moveToTrash` / `remove`: locally `softDelete` (`is_deleted = true`), remotely `PUT /<items>/{id}/trash?is_deleted=true` (never hard `DELETE`).
  - `restore`: `PUT /<items>/{id}/trash?is_deleted=false`.
  - `deleteForever`: `DELETE /<items>/{id}` plus physical local deletion.
- **`Request` DTO Alignment**: Fields that can be set at creation / full-update time (e.g., `tagIds`) must be present in both the API `*Request` DTO and `*OfflineHandler.remoteCreate`/`remoteUpdate`, otherwise the server response overwrites local edits. Fields updated separately after creation (e.g., `isArchived`, `isDeleted`, `isPinned`) should use their dedicated update endpoints so full updates do not silently revert them.

## 5. Components & References
- Sync engine: `offline-sync` (`OfflineEntityHandler`, `SyncManager`, `SyncQueueDao`, `TransactionRunner`, `NetworkObserver`, `AppLifecycleObserver`) — [components/docs/offline-sync.md](../../../components/docs/offline-sync.md)
- Error & fetch boundary: `network-bound-resource` — [components/docs/resource-wrappers.md](../../../components/docs/resource-wrappers.md)
- Component catalog: [components/INDEX.md](../../../components/INDEX.md)
