/*
 * @component: jooby-utils
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.util

import io.jooby.value.Value
import io.jooby.exception.TypeMismatchException
import kotlin.uuid.Uuid

fun Value.uuidValue(): Uuid = try {
    Uuid.parse(value())
} catch (e: IllegalArgumentException) {
    throw TypeMismatchException(name().orEmpty(), Uuid::class.java, e)
}

fun Value.uuidValue(default: Uuid): Uuid = uuidValueOrNull() ?: default

fun Value.uuidValueOrNull(): Uuid? {
    val str = valueOrNull() ?: return null
    return try {
        Uuid.parse(str)
    } catch (_: IllegalArgumentException) {
        null
    }
}
