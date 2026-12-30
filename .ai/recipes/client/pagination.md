# Recipe: Client Pagination (`Paginator` vs Simple `Flow<List<T>>`)

Choose between a plain reactive list and an offline-first windowed `Paginator`.

## 1. When to Use
| Scenario | Recommended Approach |
| :--- | :--- |
| Small / bounded lists (≤ ~50 items: tags, projects, settings, categories) | Simple `Flow<List<T>>` / `CacheableResource<List<T>, UiError>` |
| Growing or unbounded feeds (> 50 items: notes, transactions, messages, search) | Windowed `Paginator<T>` + `PaginatorEffect` + `appendItem`/`prependItem` |

## 2. What NOT to Add
- `Paginator` for tiny static dictionaries or dropdowns.
- Full-list re-fetching without paging for collections that can grow past ~50 items.
- Compose `LazyListState` / `LazyGridState` dependencies inside `:client-data` (keep scroll triggers in `:compose`).

## 3. Package Structure
```text
<base>/
├── data/
│   ├── database/
│   │   ├── dao/<Domain>Dao.kt     # observeByPages(pages, pageSize) + replacePage(from, to, entities)
│   │   └── entity/<Domain>Entity.kt  # Includes globalIndex: Int to preserve server ordering
│   └── repository/<Domain>Repository.kt  # Returns Paginator<T>
└── features/<feature>/
    ├── <Feature>Screen.kt         # Calls PaginatorEffect(listState, paginator) + appendItem/prependItem
    └── <Feature>ViewModel.kt      # Holds StateFlow<Paginator<T>>, binds uiState via RefreshHandler
```

### Room `Entity` & `DAO` Page Replacement Pattern
Store `globalIndex: Int` on paginated entities so local SQLite ordering always matches server sorting:
```kotlin
@Dao
interface ItemDao {
    @Upsert
    suspend fun upsert(items: List<ItemEntity>)

    @Query("DELETE FROM items WHERE global_index BETWEEN :fromIndex AND :toIndex")
    suspend fun deleteRange(fromIndex: Int, toIndex: Int)

    @Transaction
    suspend fun replacePage(fromIndex: Int, toIndex: Int, entities: List<ItemEntity>) {
        deleteRange(fromIndex, toIndex)
        upsert(entities)
    }

    @Query("UPDATE items SET is_deleted = 1, sync_status = :status WHERE id = :id")
    suspend fun softDelete(id: ItemId, status: SyncStatus)
}
```

> **Important (`replacePage` vs `upsert`):** Call `replacePage(fromIndex, toIndex, entities)` (`DELETE FROM items WHERE global_index BETWEEN ...`) **only** for the unfiltered `All` feed (no search query, no tags, no context/project, no reminder flag). For filtered views (Archive, Trash, Inbox, Project, Search, Tags), call `dao.upsert(entities)` instead — otherwise an empty filtered page wipes the first `pageSize` cached rows belonging to other contexts.

## 4. Components & References
- Core engine: `paginator` (`components:client-data`) — [components/docs/paginator.md](../../../components/docs/paginator.md)
- Compose UI & scroll triggers: `paginator-ui` (`components:compose`)
- Pull-to-refresh container: `pull-to-refresh` (`components:compose`)
- Component catalog: [components/INDEX.md](../../../components/INDEX.md)
