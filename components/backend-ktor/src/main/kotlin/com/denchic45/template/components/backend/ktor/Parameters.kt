/*
 * @component: ktor-params
 * @module: components:backend-ktor
 * @targets: jvm
 * @requires: ktor-server-core, kotlinx-datetime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.ktor

import io.ktor.http.Parameters
import io.ktor.server.plugins.MissingRequestParameterException
import io.ktor.server.plugins.ParameterConversionException
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant
import kotlin.uuid.Uuid

fun Parameters.getUuidOrFail(name: String): Uuid {
    val value = get(name) ?: throw MissingRequestParameterException(name)
    return try {
        Uuid.parse(value)
    } catch (e: IllegalArgumentException) {
        throw ParameterConversionException(parameterName = name, type = "Uuid", cause = e)
    }
}

fun Parameters.getUuid(name: String): Uuid? {
    val value = get(name) ?: return null
    return try {
        Uuid.parse(value)
    } catch (e: IllegalArgumentException) {
        throw ParameterConversionException(parameterName = name, type = "Uuid", cause = e)
    }
}

fun Parameters.getUuidList(name: String): List<Uuid> {
    val rawValues = getAll(name) ?: return emptyList()
    return rawValues
        .flatMap { it.split(',') }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { value ->
            try {
                Uuid.parse(value)
            } catch (e: IllegalArgumentException) {
                throw ParameterConversionException(parameterName = name, type = "Uuid", cause = e)
            }
        }
}

fun Parameters.getInt(name: String): Int? {
    val value = get(name) ?: return null
    return value.toIntOrNull()
        ?: throw ParameterConversionException(parameterName = name, type = "Int")
}

fun Parameters.getInt(name: String, default: Int): Int =
    getInt(name) ?: default

fun Parameters.getLongOrFail(name: String): Long {
    val value = get(name) ?: throw MissingRequestParameterException(name)
    return value.toLongOrNull()
        ?: throw ParameterConversionException(parameterName = name, type = "Long")
}

fun Parameters.getLong(name: String): Long? {
    val value = get(name) ?: return null
    return value.toLongOrNull()
        ?: throw ParameterConversionException(parameterName = name, type = "Long")
}

fun Parameters.getBoolean(name: String): Boolean? {
    val value = get(name) ?: return null
    return value.toBooleanStrictOrNull()
        ?: throw ParameterConversionException(parameterName = name, type = "Boolean")
}

inline fun <reified T : Enum<T>> Parameters.getEnum(name: String): T? {
    val value = get(name) ?: return null
    return enumValues<T>().firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: throw ParameterConversionException(parameterName = name, type = T::class.simpleName ?: "Enum")
}

fun Parameters.getInstant(name: String): Instant? {
    val value = get(name) ?: return null
    return try {
        Instant.parse(value)
    } catch (e: IllegalArgumentException) {
        throw ParameterConversionException(parameterName = name, type = "Instant", cause = e)
    }
}

fun Parameters.getLocalDateTime(name: String): LocalDateTime? {
    val value = get(name) ?: return null
    return try {
        LocalDateTime.parse(value)
    } catch (e: Exception) {
        throw ParameterConversionException(parameterName = name, type = "LocalDateTime", cause = e)
    }
}

fun Parameters.getLocalDate(name: String): LocalDate? {
    val value = get(name) ?: return null
    return try {
        LocalDate.parse(value)
    } catch (e: Exception) {
        throw ParameterConversionException(parameterName = name, type = "LocalDate", cause = e)
    }
}
