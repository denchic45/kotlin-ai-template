package com.denchic45.template.backend

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.Test
import org.koin.ktor.ext.get
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class HealthTest {

    @Test
    fun healthEndpointsReturnOkWhenDatabaseIsReady() = testApplication {
        application {
            configureApp(isTest = true)
        }
        val health = client.get("/health")
        assertEquals(HttpStatusCode.OK, health.status)
        assertEquals("OK", health.bodyAsText())

        val live = client.get("/health/live")
        assertEquals(HttpStatusCode.OK, live.status)
        assertEquals("OK", live.bodyAsText())

        val ready = client.get("/health/ready")
        assertEquals(HttpStatusCode.OK, ready.status)
        assertEquals("OK", ready.bodyAsText())
    }

    @Test
    fun readinessReturns503WhenDatabaseIsClosed() = testApplication {
        application {
            configureApp(isTest = true)
            get<DatabaseFactory>().close()
        }
        val live = client.get("/health/live")
        assertEquals(HttpStatusCode.OK, live.status)
        assertEquals("OK", live.bodyAsText())

        val ready = client.get("/health/ready")
        assertEquals(HttpStatusCode.ServiceUnavailable, ready.status)
        assertEquals("UNAVAILABLE", ready.bodyAsText())
    }

    @Test
    fun requestIdIsGeneratedAndEchoed() = testApplication {
        application {
            configureApp(isTest = true)
        }
        val generated = client.get("/health/live")
        assertEquals(HttpStatusCode.OK, generated.status)
        assertFalse(generated.headers[HttpHeaders.XRequestId].isNullOrBlank())

        val echoed = client.get("/health/live") {
            header(HttpHeaders.XRequestId, "req-12345")
        }
        assertEquals(HttpStatusCode.OK, echoed.status)
        assertEquals("req-12345", echoed.headers[HttpHeaders.XRequestId])
    }
}
