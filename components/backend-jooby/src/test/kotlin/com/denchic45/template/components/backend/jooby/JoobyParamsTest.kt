package com.denchic45.template.components.backend.jooby

import com.denchic45.template.components.backend.jooby.util.getBoolean
import com.denchic45.template.components.backend.jooby.util.getEnum
import com.denchic45.template.components.backend.jooby.util.getInstant
import com.denchic45.template.components.backend.jooby.util.getInt
import com.denchic45.template.components.backend.jooby.util.getLocalDate
import com.denchic45.template.components.backend.jooby.util.getLocalDateTime
import com.denchic45.template.components.backend.jooby.util.getLong
import com.denchic45.template.components.backend.jooby.util.getLongOrFail
import com.denchic45.template.components.backend.jooby.util.getUuid
import com.denchic45.template.components.backend.jooby.util.getUuidList
import com.denchic45.template.components.backend.jooby.util.getUuidOrFail
import io.jooby.StatusCode
import io.jooby.exception.StatusCodeException
import io.jooby.test.MockContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class JoobyParamsTest {

    private enum class SampleSort {
        CREATED_AT,
        TITLE,
    }

    @Test
    fun parsesValidTypesAndDefaults() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        val id3 = Uuid.random()
        val ts = Instant.parse("2026-06-01T10:15:30Z")
        val ldt = LocalDateTime.parse("2026-06-01T10:15:30")
        val ld = LocalDate.parse("2026-06-01")

        val ctx = MockContext().setQueryString(
            "?id=$id1&limit=20&userId=42&flag=true&sort=title&ts=$ts&ldt=$ldt&ld=$ld&tagId=$id1,$id2&tagId=$id3"
        )
        val params = ctx.query()

        assertEquals(id1, params.getUuidOrFail("id"))
        assertEquals(id1, params.getUuid("id"))
        assertNull(params.getUuid("missing"))
        assertEquals(listOf(id1, id2, id3), params.getUuidList("tagId"))
        assertEquals(emptyList(), params.getUuidList("missingTags"))

        assertEquals(20, params.getInt("limit"))
        assertEquals(20, params.getInt("limit", default = 10))
        assertEquals(10, params.getInt("missingInt", default = 10))

        assertEquals(42L, params.getLong("userId"))
        assertEquals(42L, params.getLongOrFail("userId"))
        assertNull(params.getLong("missingLong"))

        assertEquals(true, params.getBoolean("flag"))
        assertNull(params.getBoolean("missingBool"))

        assertEquals(SampleSort.TITLE, params.getEnum<SampleSort>("sort"))
        assertNull(params.getEnum<SampleSort>("missingSort"))

        assertEquals(ts, params.getInstant("ts"))
        assertEquals(ldt, params.getLocalDateTime("ldt"))
        assertEquals(ld, params.getLocalDate("ld"))
    }

    @Test
    fun throwsBadRequestOnMissingOrInvalidParameters() {
        val ctx = MockContext().setQueryString(
            "?id=not-uuid&num=abc&flag=maybe&sort=unknown&ts=bad&ldt=bad&ld=bad&tagId=invalid"
        )
        val params = ctx.query()

        fun assertBadRequest(block: () -> Unit) {
            val ex = assertThrows<StatusCodeException> { block() }
            assertEquals(StatusCode.BAD_REQUEST, ex.statusCode)
        }

        assertBadRequest { params.getUuidOrFail("missing") }
        assertBadRequest { params.getUuidOrFail("id") }
        assertBadRequest { params.getUuid("id") }
        assertBadRequest { params.getUuidList("tagId") }
        assertBadRequest { params.getInt("num") }
        assertBadRequest { params.getLongOrFail("missing") }
        assertBadRequest { params.getLong("num") }
        assertBadRequest { params.getBoolean("flag") }
        assertBadRequest { params.getEnum<SampleSort>("sort") }
        assertBadRequest { params.getInstant("ts") }
        assertBadRequest { params.getLocalDateTime("ldt") }
        assertBadRequest { params.getLocalDate("ld") }
    }
}
