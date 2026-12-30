package com.denchic45.template.components.backend.ktor

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.plugins.MissingRequestParameterException
import io.ktor.server.plugins.ParameterConversionException
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class KtorComponentsTest {

    @Test
    fun parametersParseUuidIntAndBoolean() {
        val id = Uuid.random()
        val params = Parameters.build {
            append("id", id.toString())
            append("limit", "20")
            append("flag", "true")
            append("bad", "nope")
        }
        assertEquals(id, params.getUuidOrFail("id"))
        assertEquals(20, params.getInt("limit"))
        assertEquals(20, params.getInt("limit", default = 10))
        assertEquals(10, params.getInt("missing", default = 10))
        assertEquals(true, params.getBoolean("flag"))
        assertFailsWith<ParameterConversionException> { params.getInt("bad") }
    }

    @Test
    fun parametersParseStringLongInstantAndUuidList() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        val id3 = Uuid.random()
        val ts = Instant.parse("2026-05-01T12:30:00Z")
        val params = Parameters.build {
            append("q", "kotlin")
            append("userId", "42")
            append("badLong", "abc")
            append("updatedSince", ts.toString())
            append("badInstant", "not-a-timestamp")
            append("tagId", "$id1, $id2")
            append("tagId", id3.toString())
            append("badTagId", "$id1,invalid")
        }

        assertEquals(42L, params.getLong("userId"))
        assertEquals(42L, params.getLongOrFail("userId"))
        assertNull(params.getLong("missingLong"))
        assertFailsWith<MissingRequestParameterException> { params.getLongOrFail("missingLong") }
        assertFailsWith<ParameterConversionException> { params.getLong("badLong") }

        assertEquals(ts, params.getInstant("updatedSince"))
        assertNull(params.getInstant("missingInstant"))
        assertFailsWith<ParameterConversionException> { params.getInstant("badInstant") }

        assertEquals(listOf(id1, id2, id3), params.getUuidList("tagId"))
        assertEquals(emptyList(), params.getUuidList("missingTagId"))
        assertFailsWith<ParameterConversionException> { params.getUuidList("badTagId") }
    }

    @Test
    fun swaggerRoutesExposeOpenApiJson() = testApplication {
        application {
            routing {
                swaggerRoutes(title = "Test API")
                get("/ping") { call.respondText("pong") }
            }
        }
        val response = client.get("/openapi.json")
        assertEquals(HttpStatusCode.OK, response.status)
        assert(response.bodyAsText().contains("Test API"))
    }
}
