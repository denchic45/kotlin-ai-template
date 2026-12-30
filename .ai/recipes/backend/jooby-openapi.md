# Recipe: Jooby OpenAPI & Swagger UI Documentation

Build-time OpenAPI 3 specification generation for Jooby (`io.jooby:jooby-openapi`) paired with automatic Swagger UI serving (`io.jooby:jooby-swagger-ui`) via `OpenAPIModule`.

## 1. When to Use
- Jooby (`backend-jooby`) backends exposing REST endpoints that need `/openapi.json`, `/openapi.yaml`, and interactive Swagger UI (`/swagger`).

## 2. What NOT to Add
- Hand-maintained duplicate `openapi.yaml` files that drift from actual route handlers.
- Leaving `OpenAPIModule` enabled without restricting it in production if your API schema must stay private (gate it with config, e.g. `appConfig.enableSwagger`).
- Mixing Ktor's `.describe { ... }` DSL — Jooby generates OpenAPI specs from bytecode, annotations, and KDoc via the `io.jooby.openAPI` Gradle plugin.

## 3. Gradle Configuration (`backend-jooby/build.gradle.kts`)
All artifacts are already declared in `gradle/libs.versions.toml` (`jooby = "4.6.0"`):

```kotlin
plugins {
    id("template.backend.app")
    alias(libs.plugins.jooby.openapi)
}

dependencies {
    // ... existing jooby-bom / bundles.jooby
    implementation(libs.jooby.openapi)
    implementation(libs.jooby.swagger.ui)
}

// Ensure the spec is generated before packaging the JAR
tasks.named("jar") {
    dependsOn("openAPI")
}
```

## 4. Application Setup (`Application.kt`)
Install `OpenAPIModule()` inside your `Kooby` block. When `io.jooby:jooby-swagger-ui` is on the classpath, `OpenAPIModule` automatically serves Swagger UI alongside the generated spec:

```kotlin
import io.jooby.OpenAPIModule

class Application(isTest: Boolean = false) : Kooby({
    // ... KoinKooby, X-Request-Id filter, error handler, configureDatabase()

    if (!isTest) {
        install(OpenAPIModule())
    }

    // Routes...
})
```

### Route / Spec Annotations
Jooby's build-time analyzer extracts metadata from route definitions and optional Swagger/OpenAPI annotations (`io.swagger.v3.oas.annotations.*`). Keep internal routes such as `/health`, `/health/live`, and `/health/ready` excluded from the public API specification (e.g. `@Hidden` on controller methods or `openAPI` plugin route filtering).

### Smoke Test Checks (`MockRouter` / `jooby-test-harness`)
- Run `./gradlew openAPI` (or `./gradlew check`) to verify the spec generates cleanly without bytecode analysis errors.
- If `OpenAPIModule()` is enabled in tests, verify `GET /openapi.json` returns `200 OK` with expected paths and title, and `GET /swagger` returns `200 OK` with HTML content.

## 5. References
- Compare with Ktor OpenAPI recipe: [ktor-openapi.md](ktor-openapi.md)
- Stack guide: [backend-jooby.md](../../stacks/backend-jooby.md)
- Test harness: `jooby-test-harness` (`components:backend-jooby`) — [components/INDEX.md](../../../components/INDEX.md)
