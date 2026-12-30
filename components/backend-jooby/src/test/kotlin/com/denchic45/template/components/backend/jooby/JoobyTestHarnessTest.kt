package com.denchic45.template.components.backend.jooby

import com.denchic45.template.components.backend.jooby.test.headerValue
import com.denchic45.template.components.backend.jooby.test.jsonBody
import com.denchic45.template.components.backend.jooby.test.postJson
import com.denchic45.template.components.backend.jooby.test.putJson
import com.denchic45.template.components.backend.jooby.test.withJoobyTest
import com.denchic45.template.components.backend.jooby.util.body
import com.denchic45.template.components.backend.jooby.util.sendJson
import io.jooby.Route
import io.jooby.StatusCode
import io.jooby.kt.Kooby
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test
import org.koin.core.context.GlobalContext
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JoobyTestHarnessTest {

    @Serializable
    private data class EchoDto(val message: String)

    private fun testApp(): Kooby = Kooby({
        use(Route.Filter { next ->
            Route.Handler { ctx ->
                ctx.setResponseHeader("X-Request-Id", "req-test-1")
                next.apply(ctx)
            }
        })
        post("/echo") {
            val dto = ctx.body<EchoDto>()
            ctx.setResponseCode(StatusCode.CREATED).sendJson(dto)
        }
        put("/echo") {
            val dto = ctx.body<EchoDto>()
            ctx.sendJson(dto)
        }
    })

    @Test
    fun executesFiltersSendsJsonDecodesResponseAndStopsKoin() {
        withJoobyTest(testApp()) { router ->
            router.postJson("/echo", EchoDto("hello")) { rsp ->
                assertEquals(StatusCode.CREATED, rsp.statusCode)
                assertEquals("req-test-1", rsp.headerValue("x-request-id"))
                assertEquals(EchoDto("hello"), rsp.jsonBody<EchoDto>())
            }

            router.putJson("/echo", EchoDto("updated")) { rsp ->
                assertEquals(StatusCode.OK, rsp.statusCode)
                assertEquals(EchoDto("updated"), rsp.jsonBody<EchoDto>())
            }
        }
        assertNull(GlobalContext.getOrNull())
    }
}
