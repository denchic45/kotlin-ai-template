# Package Structure

Standard directory and package layout for shared contracts, client apps (KMP & Android-only), and backend modules.

## 1. Shared Contracts (`common/src/commonMain`)

Root package: `<base>.api` (and `<base>.serializer`).

```text
<base>/
├── api/
│   ├── error/
│   │   ├── ApiError.kt              # Sealed error hierarchy with httpCode
│   │   ├── AuthErrors.kt
│   │   └── <Domain>Errors.kt        # e.g., NoteErrors.kt, TagErrors.kt
│   ├── response/
│   │   └── ApiResult.kt             # Shared response wrapper
│   └── <domain>/                    # One package per domain (auth/profile, note, project, tag)
│       ├── <Domain>Api.kt           # Shared Ktor client interface/impl
│       └── model/
│           ├── <Domain>Id.kt        # Strongly typed value class ID
│           ├── <Domain>Request.kt
│           ├── <Domain>Response.kt
│           └── <Filter/Enum>.kt
└── serializer/
    └── InstantIsoSerializer.kt      # Shared kotlinx.serialization serializers
```

## 2. Client Apps (KMP `shared/src/commonMain` & Android-only `app/src/main`)

Both KMP and Android-only use the same hybrid **`core` / `data` / `features`** layout.

```text
<base>/
├── core/                            # Reusable app-wide infrastructure (no feature code)
│   ├── crypto/                      # Tink / encryption helpers
│   ├── di/                          # Koin root modules (AppModule, CoreModule, NetworkModule, ViewModelModule)
│   ├── lifecycle/                   # AppLifecycleObserver
│   ├── network/                     # HttpClient setup, NetworkBoundResource, Auth plugins
│   ├── paginator/                   # Paginator & PaginatorUIState
│   ├── presentation/
│   │   ├── error/                   # Failure -> UiError mapping, ActionErrorDisplayType
│   │   ├── handlers/                # ErrorHandler, LoadingHandler, RefreshHandler, EventHandler, UrlHandler
│   │   ├── model/                   # UiText, UiImage
│   │   └── validator/               # compositeValidator, Operator, Condition
│   ├── resource/                    # Resource<T>, CacheableResource<T>
│   ├── theme/                       # Material 3 color, typography, spacing
│   ├── ui/
│   │   ├── components/              # Shared Compose widgets, AppEventHost, AppLoadingHost, ResourceUI
│   │   ├── dialog/                  # Reusable dialogs
│   │   ├── extension/               # getStringResource(), rememberPainter(), etc.
│   │   ├── navigation/              # Destinations, AppNavDisplay, router/
│   │   └── overlay/                 # Overlay scene strategies, ExitController
│   └── util/
│       ├── Loggers.kt               # Kermit initLogging & tags
│       └── arrow/                   # Either/Ior helper extensions
├── data/                            # Unified data layer across all domains
│   ├── database/
│   │   ├── AppDatabase.kt
│   │   ├── dao/                     # Room DAOs (*Dao.kt)
│   │   └── entity/                  # Room entities (*Entity.kt)
│   ├── mapper/                      # ALL DTO <-> Entity <-> Domain mappers live here
│   ├── model/                       # Client-side domain/input models (e.g., CreateNote, UpdateNote)
│   ├── repository/                  # *Repository.kt
│   ├── service/                     # Client services wrapping APIs/local sources
│   ├── storage/                     # DataStore preferences & typed settings
│   └── sync/                        # SyncManager, OfflineEntityHandler
└── features/
    └── <feature>/                   # Screen-scoped UI + ViewModel + local state only
        ├── <Feature>Screen.kt
        ├── <Feature>ViewModel.kt
        └── <Feature>UiState.kt      # (or inside ViewModel file for small screens)
```

### Key Client Rule
- Do **not** create `features/<feature>/data/` subpackages for mappers, DAOs, or repositories. Place all mappers in `data/mapper/`, repositories in `data/repository/`, and database definitions in `data/database/`.

## 3. Backend Modules (Domain Packages)

Root package: `<base>.backend`.

### `:core` (Pure Domain & Database — no web framework)
```text
<base>.backend/
├── core/
│   ├── config/AppConfig.kt          # Typesafe Config wrapper
│   ├── database/
│   │   ├── Database.kt              # initDatabase(), resetDatabase(), databaseModule()
│   │   ├── connection/              # DatabaseFactory, DatabaseFactoryImpl, DatabaseFactoryTest
│   │   ├── table/                   # Pure Exposed tables & *Entity DAOs (no Raise)
│   │   └── transaction/             # dbTransaction, dbQuery, suspendDbTransaction, suspendDbQuery
│   └── di/CoreModule.kt
├── auth/                            # AuthService, JwtService interface, AuthModule
├── user/                            # UserEntityExt, UserRepository, UserService, UserModule
└── <domain>/                        # e.g., note/, project/, tag/
    ├── <Domain>EntityExt.kt         # Entity.Companion extensions with Raise<ApiError>
    ├── <Domain>Repository.kt        # Data access returning DTO/Response
    ├── <Domain>Service.kt           # Optional: only for orchestration / complex rules
    └── <Domain>Module.kt            # Koin DI module
```

### `:app-ktor` (Ktor Web Adapter)
```text
<base>.backend/
├── Application.kt                   # EngineMain + configureApp(isTest, enableSwagger)
├── auth/KtorJwtService.kt
├── core/util/
│   ├── RouteEither.kt               # RoutingContext.routeEither + RouteEitherHandledKey
│   └── Parameters.kt                # Query/path parameter parsers
├── plugins/                         # Koin, Security, Serialization, StatusPages, Monitoring, HTTP, Database, Routing, Swagger
└── <domain>/<Domain>Routing.kt      # Ktor routes + OpenAPI .describe blocks
```

### `:app-jooby` (Jooby Web Adapter)
```text
<base>.backend/
├── Application.kt                   # Kooby subclass + runApp(NettyServer)
├── auth/
│   ├── AuthRouting.kt
│   └── jwt/                         # AuthFilter, JoobyJwtService, JwtModule, JwtPayload
├── core/
│   ├── config/JoobyConfig.kt
│   ├── database/DatabaseConfig.kt
│   ├── di/KoinKooby.kt
│   ├── logging.kt
│   └── util/                        # RouteEither, respond, context, BearerTokens
└── <domain>/<Domain>Routing.kt
```
