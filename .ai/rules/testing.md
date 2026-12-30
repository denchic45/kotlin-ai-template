# Testing Conventions

Standard test frameworks, structure, and verification commands across client and backend stacks.

## 1. Test Frameworks

Always keep JUnit 4 and JUnit Jupiter separated in `gradle/libs.versions.toml`:

| Scope | Framework | Notes |
| :--- | :--- | :--- |
| KMP `commonTest` | `kotlin.test` | Platform-independent logic, mappers, ViewModels, validators |
| KMP `jvmTest` / `androidHostTest` / `iosTest` | `kotlin.test` | Target-specific checks |
| Backend (`:core`, `:app-ktor`, `:app-jooby`) | `junit-jupiter` (`6.1.3`) + `kotlin.test` | JUnit 5 `@Test`, `@Nested`, `@BeforeEach` |
| Android instrumented tests | `junit4` (`4.13.2`) + `androidx-testExt` / `espresso` | Legacy AndroidJUnit4 runner only |

## 2. Backend API Integration Tests (Ktor)

API tests run against the real Ktor application backed by an in-memory H2 database (`DatabaseFactoryTest`) and `resetDatabase()` between tests.

### Base Test Harness (`BaseApiTest` + `ApiTestExtension`)
- Extend `BaseApiTest : KoinComponent` (annotated with `@ExtendWith(ApiTestExtension::class)`).
- Inject shared KMP API clients directly (`authApi`, `userApi`, `noteApi`, `projectApi`, `tagApi`) backed by `TestClientModule`.
- Use built-in auth helpers:
  - `registerAndGetTokens(email, password, nickname)`
  - `authenticate(email, password, nickname)` — registers and sets the active bearer token on `TokenHolder`.
  - `setAuthToken(token)` — switches user context or clears auth (`null`).

### Test Organization
Group scenarios with `@Nested` inner classes and descriptive backtick names:
```kotlin
class NoteApiTest : BaseApiTest() {

    @Nested
    inner class Create {
        @BeforeEach
        suspend fun setup() { authenticate() }

        @Test
        suspend fun `creates note with title and content`() {
            val result = noteApi.create(NoteRequest(title = "First", content = "Body"))
            val note = assertIs<Either.Right<NoteResponse>>(result).value
            assertEquals("First", note.title)
        }
    }

    @Nested
    inner class ReadAndFilter { /* get by id, missing id -> NotFound, query/context filters */ }

    @Nested
    inner class UpdateAndDelete { /* field updates, flags, permanent delete */ }

    @Nested
    inner class SecurityAndIsolation { /* unauthenticated -> InvalidToken, cross-user isolation -> NotFound */ }
}
```
Always assert exact typed errors (`Either.Left(NoteNotFound(id))`, `InvalidToken`) rather than only checking `isLeft()`.

## 3. Client Testing (KMP & Android-only)
- Keep ViewModels, mappers, and validators free of Android `Context` and Compose runtime so they run fast in `commonTest` / `jvmTest`.
- Mock repositories/delegates at interface boundaries (`ErrorHandler`, `RefreshHandler`, `LoadingHandler`).
- Test both happy paths and failure mapping (`Failure` → `UiError`).

## 4. Verification Commands
```bash
# Convention plugins (compile + validatePlugins)
cd templates/build-logic && ./gradlew check

# Backend (compile + all JUnit 5 tests)
./gradlew check

# KMP shared module compilation checks
./gradlew :shared:compileAndroidMain
./gradlew :shared:compileKotlinJvm
```
Note: iOS simulator test tasks (`iosSimulatorArm64Test`) require macOS and are automatically skipped on Linux/Windows hosts.
