package com.denchic45.template.backend.core.util

import io.ktor.http.*
import io.ktor.server.plugins.*
import io.ktor.server.util.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.uuid.Uuid

fun Parameters.getUuid(name: String): Uuid? {
    val value = get(name) ?: return null
    return try {
        Uuid.parse(value)
    } catch (e: IllegalArgumentException) {
        throw ParameterConversionException(parameterName = name, type = "UUID", cause = e)
    }
}

fun Parameters.getUuidOrFail(name: String): Uuid {
    val value = getOrFail(name)
    return try {
        Uuid.parse(value)
    } catch (e: IllegalArgumentException) {
        throw ParameterConversionException(parameterName = name, type = "UUID", cause = e)
    }
}

inline fun <reified T : Enum<T>> Parameters.getEnum(name: String): T? {
    val value = get(name) ?: return null
    return try {
        enumValueOf<T>(value)
    } catch (e: IllegalArgumentException) {
        throw ParameterConversionException(parameterName = name, type = T::class.simpleName ?: "Enum", cause = e)
    }
}

inline fun <reified T : Enum<T>> Parameters.getEnumOrFail(name: String): T {
    val value = getOrFail(name)
    return try {
        enumValueOf<T>(value)
    } catch (e: IllegalArgumentException) {
        throw ParameterConversionException(parameterName = name, type = T::class.simpleName ?: "Enum", cause = e)
    }
}

fun Parameters.getInt(name: String): Int? {
    val value = get(name) ?: return null
    return value.toIntOrNull() ?: throw ParameterConversionException(parameterName = name, type = "Int")
}

fun Parameters.getIntOrFail(name: String): Int {
    val value = getOrFail(name)
    return value.toIntOrNull() ?: throw ParameterConversionException(parameterName = name, type = "Int")
}

fun Parameters.getLong(name: String): Long? {
    val value = get(name) ?: return null
    return value.toLongOrNull() ?: throw ParameterConversionException(parameterName = name, type = "Long")
}

fun Parameters.getBoolean(name: String): Boolean? {
    val value = get(name) ?: return null
    return value.toBooleanStrictOrNull() ?: throw ParameterConversionException(parameterName = name, type = "Boolean")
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
