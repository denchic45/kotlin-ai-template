package com.denchic45.template.backend.core.util

import io.jooby.value.Value
import io.jooby.exception.TypeMismatchException
import kotlin.uuid.Uuid

fun Value.uuidValue(): Uuid {
    return try {
        Uuid.parse(value())
    } catch (e: IllegalArgumentException) {
        throw TypeMismatchException(name().orEmpty(), Uuid::class.java, e)
    }
}

fun Value.uuidValue(default: Uuid): Uuid {
    return uuidValueOrNull() ?: default
}

fun Value.uuidValueOrNull(): Uuid? {
    val str = valueOrNull() ?: return null
    return try {
        Uuid.parse(str)
    } catch (_: IllegalArgumentException) {
        null
    }
}
