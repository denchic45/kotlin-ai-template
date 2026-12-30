# Offline Sync Queue (`offline-sync`)

Framework-agnostic offline mutation queue and DAG-aware sync engine in `components:client-data` (`com.denchic45.template.components.sync`).

## Components
- `SyncModels.kt`: `ActionType` (`CREATE`, `UPDATE`, `DELETE`), `SyncStatus` (`SYNCED`, `PENDING_CREATE`, `PENDING_UPDATE`, `PENDING_DELETE`, `SYNC_FAILED`), `SyncDependency(entityType, entityId)`, `SyncResult`, and `TransactionRunner`.
- `SyncQueueEntity` & `SyncQueueDao`: Room 3 table (`sync_queue`) with parent link `(depends_on_entity_type, depends_on_entity_id)` and helpers (`getDependents`, `getAllForEntity`, `deleteByIds`, `enqueueOrCollapse`).
- `AppLifecycleObserver` (`FOREGROUND` / `BACKGROUND`).
- `NetworkObserver` (`CONNECTED` / `DISCONNECTED`):
  - Android: `AndroidNetworkObserver(context)` (`ConnectivityManager.NetworkCallback`).
  - JVM/Desktop: `DesktopNetworkObserver(scope)` (TCP reachability polling).
  - iOS: `IosNetworkObserver()` (`nw_path_monitor`).
- `OfflineEntityHandler<ID, T>`: atomic local write + enqueue + immediate sync attempt, `dependency(id)`, `retry(...)`, and cascade hooks (`cascadeCancelChildrenOnDelete`, `onCascadeDeleteLocal`, `onCascadeCleanup`).
- `SyncManager`: reacts to `(NetworkStatus.CONNECTED && AppLifecycleState.FOREGROUND)` and drains the queue in DAG waves with bounded parallelism (`Semaphore(maxParallelism = 3)`).

## DAG Dependencies & Parallel Execution
- **Parent links**: pass `dependsOn = parentHandler.dependency(parentId)` when calling `childHandler.create(...)` / `update(...)`.
- **Ready condition**: an item is ready when it is the **FIFO head** for its own `(entityType, entityId)` AND its parent `(dependsOnEntityType, dependsOnEntityId)` is no longer in `sync_queue`.
- **Parallel waves**: independent entities (and multiple uploads belonging to an already-synced parent) run concurrently up to `maxParallelism`.
- **Non-blocking transient errors**: a `5xx` failure on one entity defers only that item and its dependents; unrelated branches continue syncing. `NoConnection`/`Timeout` pauses further waves until conditions recover.

## Cascading Cancellation & File Cleanup
- **`cascadeCancelChildrenOnDelete`** (default `true`; set to `false` for soft-delete like moving a note to Trash):
  - When hard-deleting a parent that is still `PENDING_CREATE`: collapses the parent `CREATE` (no remote `DELETE`), cancels queued/in-flight dependent jobs, removes DB rows inside `transactionRunner.run { ... }`, then invokes `onCascadeCleanup(id, content)` **strictly after transaction commit** (e.g., to delete local files from disk).
  - When hard-deleting a parent that is already `SYNCED` on the server while children are queued/uploading: cancels in-flight & queued children, deletes their DB rows, cleans up their files post-commit, and sends parent `DELETE` to the server.
- **Explicit cascade cancel**: call `syncManager.cancelEntityAndChildren(handler.key, handler.serializeId(id))` (e.g., before `deleteForever`).
- **Race safety**: `activeJobs` tracks in-flight coroutines; results for cancelled items are ignored so stale `SYNCED` states are never written back to the DB.

## Permanent `4xx` Failure & Retry
- On a permanent failure (`4xx`) of a parent `CREATE`, `SyncManager` removes the parent and its transitive dependents from `sync_queue` and marks **all of them `SYNC_FAILED`** — local DB rows and files are **not** deleted automatically.
- Use `handler.retry(id, entity, action, dependsOn)` to re-enqueue a `SYNC_FAILED` item once the user taps Retry in the UI.
