# Recipe: Client JWT Authentication

Secure access + refresh token storage, automatic Ktor bearer refresh, and session expiry handling.

## 1. When to Use
- Client apps (KMP or Android-only) communicating with a JWT-protected backend.

## 2. What NOT to Add
- Storing tokens in plaintext `PreferencesDataStore` or `SharedPreferences`.
- Manually attaching `Authorization: Bearer ...` headers inside every API method.
- Logging raw tokens or passwords (always sanitize `HttpHeaders.Authorization`).
- Shipping `IosCryptoManager` pass-through stub to production without implementing Keychain / CryptoKit.
- Clearing `AuthSettingsStorage` before finishing local DB/cache cleanup (navigation switches to `Auth` immediately and the next account can briefly see stale rows).
- Skipping Ktor's in-memory `BearerAuthProvider.clearToken()` on logout, login, or register (requests will keep sending the previous account's cached bearer token).

## 3. Package Structure
```text
common/src/commonMain/<base>/api/profile/
├── AuthApi.kt
└── model/                        # LoginRequest, RegisterRequest, RefreshTokenRequest, TokensResponse

<base>/
├── core/
│   ├── crypto/CryptoManager.kt   # Android/JVM Tink AES256_GCM; iOS Keychain implementation
│   └── di/NetworkModule.kt       # Ktor Auth plugin (loadTokens / refreshTokens) + sanitized Logging
├── data/
│   ├── storage/{AuthSettingsStorage.kt, AuthSettingsSerializer.kt}
│   └── TokenManager.kt
└── features/auth/
    ├── AuthScreen.kt
    └── AuthViewModel.kt
```

### Minimal `TokenManager.refreshToken()` Pattern
```kotlin
context(params: RefreshTokensParams)
suspend fun refreshToken(): TokensResponse? {
    val refreshToken = storage.refreshToken.first() ?: return null
    return safeFetch {
        params.client.post("/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshTokenRequest(refreshToken))
            with(params) { markAsRefreshTokenRequest() }
        }.toResult<TokensResponse>()
    }.onRight { tokens ->
        storage.updateSettings {
            it.copy(token = tokens.accessToken, refreshToken = tokens.refreshToken)
        }
    }.onLeft { failure ->
        if (failure is DataFailure.HttpFailure && (failure.code == 401 || failure.code == 400)) {
            storage.clear() // Trigger logout / redirect to Auth
        }
    }.getOrNull()
}
```

### Logout & Account Switching Pattern
Always clear Ktor's cached bearer tokens **and** local data **before** clearing `AuthSettingsStorage`:
```kotlin
private val clearMutex = Mutex()

private fun clearHttpAuthCache() {
    httpClient.authProviders
        .filterIsInstance<BearerAuthProvider>()
        .forEach { it.clearToken() }
}

private suspend fun clearLocalData() = clearMutex.withLock {
    reminderScheduler.cancelAll() // Cancel any user-scoped scheduled notifications
    clearHttpAuthCache()
    withContext(Dispatchers.IO) { database.clearAllTables() }
    appSettingsStorage.clear()
}

suspend fun logout() {
    clearLocalData()    // 1. Clear notifications, HTTP auth cache, DB, and settings first
    authStorage.clear() // 2. Clear tokens last (triggers redirect to Auth)
}
```
Also call `clearHttpAuthCache()` right after storing new tokens in `login()` and `register()` so Ktor always reloads fresh tokens via `loadTokens`.

## 4. Components & References
- Encrypted storage: `secure-crypto-datastore` (`components:client-data`) — see `@note` on `IosCryptoManager`
- Backend counterpart: [backend/auth-jwt.md](../backend/auth-jwt.md)
- Header sanitization & logging: [logging.md](../../rules/logging.md)
- Component catalog: [components/INDEX.md](../../../components/INDEX.md)
