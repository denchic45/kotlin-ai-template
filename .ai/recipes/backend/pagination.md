# Recipe: Backend Pagination & Query Parameters

Standardized pagination contracts in `templates/common`, Exposed helpers in `components:backend-core`, and typed query parsing in `components:backend-ktor`.

## 1. Choose Offset vs Cursor

| Scenario | Contract (`common/`) | Exposed Helper (`components:backend-core`) |
| :--- | :--- | :--- |
| Standard paged lists with page numbers & total count (aligned with client `Paginator<T>`, 1-based `page`) | `PageRequest(page, pageSize)` → `PageResponse<T>(items, page, pageSize, totalCount)` | `Query.paginateOffset(...)` |
| Large / mutable feeds where items are inserted or deleted while scrolling | `cursor: String?` + `pageSize` → `CursorPageResponse<T>(items, nextCursor, hasMore)` | `Query.paginateByTimestampCursor(...)` |

- Defaults in `templates/common/src/commonMain/.../api/pagination/Pagination.kt`: `DEFAULT_PAGE_SIZE = 20`, `MAX_PAGE_SIZE = 100`.
- Use `PageSortOrder` (`ASC` / `DESC`) in `common/` so it does not clash with Exposed's `SortOrder`.
- Prefer **1-based `page` / `pageSize`** over raw `offset` / `limit` in API contracts so server pages match client windowed caching (`Paginator<T>`).

## 2. Parsing Query Parameters & Validating Bounds

- **Type parsing** stays at the HTTP layer (errors → `400 BadRequestError` via `StatusPages`):
  - `ktor-params` (`components:backend-ktor`): `getOrFail` (standard Ktor), `getUuid`, `getUuidOrFail`, `getUuidList`, `getInt` (+ default), `getLong`, `getLongOrFail`, `getBoolean`, `getEnum`, `getInstant`, `getLocalDateTime`, `getLocalDate`.
- **Value constraints** (e.g., `page >= 1`, `pageSize in 1..100`, `to >= from`) reuse `ValidationScope` via `.validated { ... }`.

```kotlin
get("/items") {
    val params = call.request.queryParameters
    val raw = PageRequest(
        page = params.getInt("page", default = 1),
        pageSize = params.getInt("pageSize", default = DEFAULT_PAGE_SIZE),
    )
    routeEither {
        val request = raw.validated {
            min("page", it.page, 1)
            inRange("pageSize", it.pageSize, 1..MAX_PAGE_SIZE)
        }
        itemRepository.findPage(userId, request)
    }
}
```

## 3. Exposed Helpers (`exposed-pagination`)

### Offset pagination (`PageRequest` → `PageResponse`)
```kotlin
fun findPage(userId: Long, request: PageRequest): PageResponse<ItemResponse> = dbQuery {
    val page = ItemsTable
        .selectAll()
        .where { ItemsTable.userId eq userId }
        .paginateOffset(
            page = request.safePage,
            pageSize = request.safePageSize,
            orderBy = arrayOf(ItemsTable.createdAt to SortOrder.DESC, ItemsTable.id to SortOrder.DESC),
        ) { row -> row.toItemResponse() }

    PageResponse(
        items = page.items,
        page = page.page,
        pageSize = page.pageSize,
        totalCount = page.totalCount,
    )
}
```

### Stable cursor pagination (`IdTable` overload)
For `LongIdTable` / `UuidTable`, use the `idTable = ...` overload (uses `LessOp`/`GreaterOp` + `QueryParameter` internally because `EntityID` is not `Comparable`):
```kotlin
val page = ItemsTable
    .selectAll()
    .where { ItemsTable.userId eq userId }
    .paginateByTimestampCursor(
        timestampColumn = ItemsTable.createdAt,
        idTable = ItemsTable,
        pageSize = pageSize,
        cursor = cursor,
        order = SortOrder.DESC,
        parseId = { it.toLongOrNull() },
        cursorOf = { TimestampCursor(it.createdAt, it.id.toString()) },
    ) { row -> row.toItemResponse() }
```
Map invalid cursors (`IllegalArgumentException`) to `400 BadRequestError` at the route or service boundary.

## 4. Optional Filtering & Sorting (`exposed-query-filters`)

- Define sort fields as a `@Serializable` enum with `@SerialName("snake_case")` in `common/`.
- Parse `sortBy` at the **routing layer** via `Parameters.getEnum<ItemSort>("sortBy") ?: ItemSort.CREATED_AT` (invalid values return `400`, Swagger lists all allowed values).
- Map the enum exhaustively with `when (sortBy)` in the repository.

```kotlin
// common/
@Serializable
enum class ItemSort {
    @SerialName("created_at") CREATED_AT,
    @SerialName("updated_at") UPDATED_AT,
    @SerialName("title") TITLE,
}

// repository/
val sortColumn = when (sortBy) {
    ItemSort.CREATED_AT -> ItemsTable.createdAt
    ItemSort.UPDATED_AT -> ItemsTable.updatedAt
    ItemSort.TITLE -> ItemsTable.title
}

val page = ItemsTable
    .selectAll()
    .where { ItemsTable.userId eq userId }
    .andWhereNotNull(filter.projectId) { ItemsTable.projectId eq it }
    .andWhereIf(filter.pinnedOnly) { ItemsTable.isPinned eq true }
    .ilikeIfNotBlank(filter.search, ItemsTable.title, ItemsTable.content)
    .inListIfNotEmpty(ItemsTable.status, filter.statuses)
    .applyOrderBy(sortColumn, direction) // auto tie-breaker by IdTable.id
    .paginateOffset(page = request.safePage, pageSize = request.safePageSize) { it.toItemResponse() }
```

## 5. Components & References
- Contracts: `templates/common/src/commonMain/kotlin/com/denchic45/template/api/pagination/Pagination.kt`
- Exposed helpers: `exposed-pagination`, `exposed-query-filters` — [components/INDEX.md](../../../components/INDEX.md)
- Ktor query parsing: `ktor-params` — [components/INDEX.md](../../../components/INDEX.md)
- Validation: [validation.md](validation.md)
