package com.denchic45.template.backend

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.di.get
import io.jooby.StatusCode
import io.jooby.test.MockRouter
import org.junit.jupiter.api.Test
import org.koin.core.context.stopKoin
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class HealthTest {

    @Test
    fun healthEndpointsReturnOkWhenDatabaseIsReady() {
        try {
            val router = MockRouter(Application(isTest = true))
            router.get("/health") { rsp ->
                assertEquals(StatusCode.OK, rsp.statusCode)
                assertEquals("OK", rsp.value())
            }
            router.get("/health/live") { rsp ->
                assertEquals(StatusCode.OK, rsp.statusCode)
                assertEquals("OK", rsp.value())
            }
            router.get("/health/ready") { rsp ->
                assertEquals(StatusCode.OK, rsp.statusCode)
                assertEquals("OK", rsp.value())
            }
        } finally {
            stopKoin()
        }
    }

    @Test
    fun readinessReturns503WhenDatabaseIsClosed() {
        try {
            val app = Application(isTest = true)
            app.get<DatabaseFactory>().close()
            val router = MockRouter(app)

            router.get("/health/live") { rsp ->
                assertEquals(StatusCode.OK, rsp.statusCode)
                assertEquals("OK", rsp.value())
            }
            router.get("/health/ready") { rsp ->
                assertEquals(StatusCode.SERVICE_UNAVAILABLE, rsp.statusCode)
                assertEquals("UNAVAILABLE", rsp.value())
            }
        } finally {
            stopKoin()
        }
    }

    @Test
    fun requestIdIsGeneratedAndEchoed() {
        try {
            val router = MockRouter(Application(isTest = true)).setFullExecution(true)
            router.get("/health/live") { rsp ->
                assertEquals(StatusCode.OK, rsp.statusCode)
                val header = rsp.headers.entries
                    .firstOrNull { it.key.equals("X-Request-Id", ignoreCase = true) }
                    ?.value?.toString()
                assertFalse(header.isNullOrBlank(), "Expected X-Request-Id header, got: ${rsp.headers}")
            }
        } finally {
            stopKoin()
        }
    }
}
