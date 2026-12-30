/*
 * @component: jooby-params
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin, kotlinx-datetime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.util

import io.jooby.StatusCode
import io.jooby.exception.StatusCodeException
import io.jooby.value.Value
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant
import kotlin.uuid.Uuid

private fun badRequest(name: String, expectedType: String, cause: Throwable? = null): Nothing {
    throw StatusCodeException(
        StatusCode.BAD_REQUEST,
        "Invalid parameter '$name': expected $expectedType",
        cause,
    )
}

private fun missingParameter(name: String): Nothing {
    throw StatusCodeException(
        StatusCode.BAD_REQUEST,
        "Missing required parameter '$name'",
    )
}

fun Value.getUuidOrFail(name: String): Uuid {
    val value = get(name).valueOrNull() ?: missingParameter(name)
    return try {
        Uuid.parse(value)
    } catch (e: IllegalArgumentException) {
        badRequest(name, "Uuid", e)
    }
}

fun Value.getUuid(name: String): Uuid? {
    val value = get(name).valueOrNull() ?: return null
    return try {
        Uuid.parse(value)
    } catch (e: IllegalArgumentException) {
        badRequest(name, "Uuid", e)
    }
}

fun Value.getUuidList(name: String): List<Uuid> {
    val node = get(name)
    if (node.isMissing) return emptyList()
    return node.toList()
        .flatMap { it.split(',') }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { value ->
            try {
                Uuid.parse(value)
            } catch (e: IllegalArgumentException) {
                badRequest(name, "Uuid", e)
            }
        }
}

fun Value.getInt(name: String): Int? {
    val value = get(name).valueOrNull() ?: return null
    return value.toIntOrNull() ?: badRequest(name, "Int")
}

fun Value.getInt(name: String, default: Int): Int =
    getInt(name) ?: default

fun Value.getLongOrFail(name: String): Long {
    val value = get(name).valueOrNull() ?: missingParameter(name)
    return value.toLongOrNull() ?: badRequest(name, "Long")
}

fun Value.getLong(name: String): Long? {
    val value = get(name).valueOrNull() ?: return null
    return value.toLongOrNull() ?: badRequest(name, "Long")
}

fun Value.getBoolean(name: String): Boolean? {
    val value = get(name).valueOrNull() ?: return null
    return value.toBooleanStrictOrNull() ?: badRequest(name, "Boolean")
}

inline fun <reified T : Enum<T>> Value.getEnum(name: String): T? {
    val value = get(name).valueOrNull() ?: return null
    return enumValues<T>().firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: throw StatusCodeException(
            StatusCode.BAD_REQUEST,
            "Invalid parameter '$name': expected ${T::class.simpleName ?: "Enum"}",
        )
}

fun Value.getInstant(name: String): Instant? {
    val value = get(name).valueOrNull() ?: return null
    return try {
        Instant.parse(value)
    } catch (e: IllegalArgumentException) {
        badRequest(name, "Instant", e)
    }
}

fun Value.getLocalDateTime(name: String): LocalDateTime? {
    val value = get(name).valueOrNull() ?: return null
    return try {
        LocalDateTime.parse(value)
    } catch (e: IllegalArgumentException) {
        badRequest(name, "LocalDateTime", e)
    }
}

fun Value.getLocalDate(name: String): LocalDate? {
    val value = get(name).valueOrNull() ?: return null
    return try {
        LocalDate.parse(value)
    } catch (e: IllegalArgumentException) {
        badRequest(name, "LocalDate", e)
    }
}
