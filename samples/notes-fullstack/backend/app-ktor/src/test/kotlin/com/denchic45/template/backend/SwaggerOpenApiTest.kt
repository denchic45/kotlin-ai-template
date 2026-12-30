package com.denchic45.template.backend

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.*

class SwaggerOpenApiTest {

    @Test
    fun testOpenApiJsonEndpoint() = testApplication {
        application {
            configureApp(isTest = true, enableSwagger = true)
        }

        val response = client.get("/openapi.json")
        assertEquals(HttpStatusCode.OK, response.status)

        val body = response.bodyAsText()
        assertTrue(body.isNotEmpty(), "OpenAPI spec should not be empty")

        // Title and info
        assertTrue(body.contains("KMP Fullstack Backend API"), "Spec should contain API title")
        assertTrue(body.contains("1.0.0"), "Spec should contain API version")

        // Routes
        assertTrue(body.contains("/auth/register"), "Spec should contain /auth/register")
        assertTrue(body.contains("/auth/login"), "Spec should contain /auth/login")
        assertTrue(body.contains("/auth/refresh"), "Spec should contain /auth/refresh")
        assertTrue(body.contains("/user"), "Spec should contain /user")
        assertTrue(body.contains("/projects"), "Spec should contain /projects")
        assertTrue(body.contains("/tags"), "Spec should contain /tags")
        assertTrue(body.contains("/notes"), "Spec should contain /notes")
        assertTrue(body.contains("/pin"), "Spec should contain /pin")
        assertTrue(body.contains("/archive"), "Spec should contain /archive")
        assertTrue(body.contains("/trash"), "Spec should contain /trash")
        assertTrue(body.contains("/reminder"), "Spec should contain /reminder")

        // Health endpoint must be hidden
        assertFalse(body.contains("/health"), "Spec should not contain hidden /health endpoint")

        // Bearer auth security scheme
        assertTrue(body.contains("bearerAuth"), "Spec should contain bearerAuth security scheme")
    }

    @Test
    fun testSwaggerUiEndpoint() = testApplication {
        application {
            configureApp(isTest = true, enableSwagger = true)
        }

        val response = client.get("/swagger")
        assertEquals(HttpStatusCode.OK, response.status)

        val body = response.bodyAsText()
        assertTrue(body.isNotEmpty(), "Swagger UI HTML should not be empty")
        assertTrue(body.contains("swagger-ui") || body.contains("SwaggerUIBundle") || body.contains("html"), "Swagger UI should return HTML/JS page")
    }

    @Test
    fun testOpenApiHtmlEndpoint() = testApplication {
        application {
            configureApp(isTest = true, enableSwagger = true)
        }

        val response = client.get("/openapi")
        assertEquals(HttpStatusCode.OK, response.status)

        val body = response.bodyAsText()
        assertTrue(body.isNotEmpty(), "OpenAPI HTML doc should not be empty")
        assertTrue(body.contains("html"), "OpenAPI should return HTML doc page")
    }
}
