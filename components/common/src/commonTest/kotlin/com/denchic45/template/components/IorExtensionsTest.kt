package com.denchic45.template.components

import arrow.core.Either
import arrow.core.Ior
import com.denchic45.template.components.arrow.foldNullable
import com.denchic45.template.components.arrow.onResult
import com.denchic45.template.components.arrow.toEitherLeftBiased
import com.denchic45.template.components.arrow.toNullablePair
import kotlin.test.Test
import kotlin.test.assertEquals

class IorExtensionsTest {

    @Test
    fun foldNullableAndToNullablePairHandleAllBranches() {
        assertEquals("err" to null, Ior.Left("err").toNullablePair())
        assertEquals(null to 42, Ior.Right(42).toNullablePair())
        assertEquals("err" to 42, Ior.Both("err", 42).toNullablePair())

        val folded = Ior.Both("warn", 7).foldNullable { f, s -> "$f:$s" }
        assertEquals("warn:7", folded)
    }

    @Test
    fun onResultInvokesCallbackAndReturnsSelf() {
        var seen: Pair<String?, Int?>? = null
        val ior = Ior.Both("e", 1)
        val returned = ior.onResult { f, s -> seen = f to s }
        assertEquals(ior, returned)
        assertEquals("e" to 1, seen)
    }

    @Test
    fun toEitherLeftBiasedPrefersLeftForBoth() {
        assertEquals(Either.Left("e"), Ior.Left("e").toEitherLeftBiased())
        assertEquals(Either.Right(5), Ior.Right(5).toEitherLeftBiased())
        assertEquals(Either.Left("e"), Ior.Both("e", 5).toEitherLeftBiased())
    }
}
