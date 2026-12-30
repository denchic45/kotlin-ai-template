# Recipe: Client Offline-Only Feature

Local-only storage with zero network dependencies.

## 1. When to Use
- Local notes, drafts, scratchpads, checklists, or app preferences with no backend.
- Prototypes that may add a server later but do not need network contracts yet.

## 2. What NOT to Add
- `:common` API module or `*Api` Ktor client classes.
- `NetworkBoundResource`, `safeFetch`, `observeData`, or `CacheableResource`.
- `SyncQueueEntity` / `SyncQueueDao`, `OfflineEntityHandler`, `SyncManager`, `NetworkObserver`.
- `TokenManager` or `AuthSettingsStorage`.

## 3. Package Structure
```text
<base>/
├── data/
│   ├── database/
│   │   ├── AppDatabase.kt
│   │   ├── dao/<Domain>Dao.kt
│   │   └── entity/<Domain>Entity.kt
│   ├── storage/                  # PreferencesDataStore (scalar UI prefs; keep separate from AuthSettingsStorage)
│   ├── mapper/<Domain>Mapper.kt  # Entity <-> Domain
│   └── repository/<Domain>Repository.kt
└── features/<feature>/
    ├── <Feature>Screen.kt
    └── <Feature>ViewModel.kt     # Collects Flow<List<T>> / Flow<T> directly
```

> Separate unencrypted UI settings (`AppSettingsStorage` on `DataStore<Preferences>`) from credentials (`AuthSettingsStorage` on typed `DataStore<AuthSettings>`).

## 4. Components & References
- Component catalog: [components/INDEX.md](../../../components/INDEX.md)
- Form validation: `validator` — [components/docs/validator.md](../../../components/docs/validator.md)
- Pure helpers: `collections-datetime-ext`, `arrow-ior-ext` (`components:common`)
- Conventions: [package-structure.md](../../rules/package-structure.md), [viewmodel.md](../../rules/viewmodel.md)
