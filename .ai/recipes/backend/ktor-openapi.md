# Recipe: Ktor OpenAPI & Swagger Documentation

Single-source-of-truth OpenAPI 3 specification generated directly from Ktor routing via `.describe { ... }` and verified by a smoke test.

## 1. When to Use
- Ktor backends exposing REST endpoints that need live `/openapi`, `/swagger`, and `/openapi.json`.

## 2. What NOT to Add
- Hand-maintained duplicate `openapi.yaml` files that drift from actual routes.
- Internal routes (`/health`, `/openapi.json`) leaking into the spec — always mark them `.hide()`.
- Protected routes missing `security { requirement("bearerAuth") }` or `ApiError` error responses.

## 3. Package Structure & Pattern
```text
backend-ktor/src/main/kotlin/<base>.backend/
├── plugins/Swagger.kt            # swaggerRoutes(title, version, description)
├── plugins/Routing.kt            # Mounts swaggerRoutes() when enableSwagger == true; get("/health").hide()
└── <domain>/<Domain>Routing.kt   # Annotates routes with .describe { ... }

backend-ktor/src/test/kotlin/<base>.backend/
└── SwaggerOpenApiTest.kt         # Verifies /openapi.json, /swagger, /openapi
```

### Route Annotation Snippet
```kotlin
get("/{id}") {
    val id = ItemId(call.parameters.getUuidOrFail("id"))
    routeEither { itemRepository.findById(userId, id) }
}.describe {
    summary = "Get item by ID"
    tag("Items")
    security { requirement("bearerAuth") }
    parameters { path("id") { required = true; schema = jsonSchema<String>() } }
    responses {
        HttpStatusCode.OK { schema = jsonSchema<ItemResponse>() }
        HttpStatusCode.Unauthorized { schema = jsonSchema<ApiError>() }
        HttpStatusCode.NotFound { schema = jsonSchema<ApiError>() }
    }
}
```

### Smoke Test Checks (`SwaggerOpenApiTest`)
- `GET /openapi.json` returns `200 OK` and contains expected title, version, route paths, and `bearerAuth`.
- `GET /openapi.json` does **not** contain `/health`.
- `GET /swagger` and `GET /openapi` return `200 OK` with non-empty HTML.

## 4. Components & References
- OpenAPI route helper: `ktor-openapi` (`components:backend-ktor`) — [components/INDEX.md](../../../components/INDEX.md)
- Test harness: `ktor-test-harness` (`components:backend-ktor`)
- Stack & testing guides: [backend-ktor.md](../../stacks/backend-ktor.md), [testing.md](../../rules/testing.md)
