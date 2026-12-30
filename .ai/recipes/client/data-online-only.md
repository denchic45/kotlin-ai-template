# Recipe: Client Online-Only Feature

Direct remote requests without local database persistence or caching.

## 1. When to Use
- Always-fresh data: search suggestions, live feeds, profile lookups, one-shot server actions.
- Features where stale cached data would be misleading or unnecessary.

## 2. What NOT to Add
- Room entities, DAOs, or `AppDatabase` tables for this domain.
- `CacheableResource` or `NetworkBoundResource.observeData` (use `Either<DataFailure, T>` / `RequestResult<T>` directly).
- `SyncQueue`, `OfflineEntityHandler`, or `SyncManager`.

## 3. Package Structure
```text
common/src/commonMain/<base>/api/<domain>/
├── <Domain>Api.kt
└── model/                        # <Domain>Id, <Domain>Request, <Domain>Response

<base>/
├── data/
│   ├── mapper/<Domain>Mapper.kt  # DTO <-> Domain (if needed)
│   └── repository/<Domain>Repository.kt   # Wraps API calls with safeFetch { ... }
└── features/<feature>/
    ├── <Feature>Screen.kt
    └── <Feature>ViewModel.kt     # Uses ErrorHandler.launchSafe or Resource<T>
```

### Minimal Ktor `*Api` Pattern (`common/src/commonMain`)
```kotlin
class ItemApi(private val client: HttpClient) {
    suspend fun getList(offset: Int, limit: Int): ApiResult<List<ItemResponse>> =
        client.get("/items") {
            parameter("offset", offset)
            parameter("limit", limit)
        }.toResult()

    suspend fun getById(id: ItemId): ApiResult<ItemResponse> =
        client.get("/items/${id.value}").toResult()

    suspend fun create(request: ItemRequest): ApiResult<ItemResponse> =
        client.post("/items") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()

    suspend fun delete(id: ItemId): EmptyApiResult =
        client.delete("/items/${id.value}").toEmptyResult()
}
```

## 4. Components & References
- Error & fetch helpers: `network-bound-resource` (`DataFailure`, `RequestResult`, `safeFetch`, `safeFetchMapped`, `safeObserve`) — [components/docs/resource-wrappers.md](../../../components/docs/resource-wrappers.md)
- ViewModel error handling: [viewmodel.md](../../rules/viewmodel.md)
- End-to-end error chain: [error-handling.md](../universal/error-handling.md)
- Component catalog: [components/INDEX.md](../../../components/INDEX.md)
