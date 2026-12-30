/*
 * @component: request-validation
 * @module: components:backend-core
 * @targets: jvm
 * @requires: arrow-core
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.validation

import arrow.core.raise.Raise
import kotlin.uuid.Uuid

private val EMAIL_REGEX = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")

data class ValidationViolation(
    val field: String,
    val code: String,
    val message: String,
)

class ValidationScope(
    private val prefix: String = "",
    private val target: MutableList<ValidationViolation> = mutableListOf(),
) {
    private fun qualify(field: String): String =
        if (prefix.isEmpty()) field else "$prefix.$field"

    fun violation(field: String, code: String, message: String) {
        target += ValidationViolation(
            field = qualify(field),
            code = code,
            message = message,
        )
    }

    fun check(
        field: String,
        condition: Boolean,
        code: String = "invalid",
        message: String,
    ) {
        if (!condition) violation(field, code, message)
    }

    fun notBlank(
        field: String,
        value: String?,
        message: String = "Must not be blank",
    ) {
        if (value.isNullOrBlank()) violation(field, "blank", message)
    }

    fun minLength(
        field: String,
        value: String,
        min: Int,
        message: String = "Length must be at least $min",
    ) {
        if (value.length < min) violation(field, "min_length", message)
    }

    fun maxLength(
        field: String,
        value: String,
        max: Int,
        message: String = "Length must be at most $max",
    ) {
        if (value.length > max) violation(field, "max_length", message)
    }

    fun lengthIn(
        field: String,
        value: String,
        range: IntRange,
        message: String = "Length must be between ${range.first} and ${range.last}",
    ) {
        if (value.length !in range) violation(field, "length_out_of_range", message)
    }

    fun email(
        field: String,
        value: String,
        message: String = "Invalid email address",
    ) {
        if (!EMAIL_REGEX.matches(value.trim())) violation(field, "invalid_email", message)
    }

    fun matches(
        field: String,
        value: String,
        regex: Regex,
        code: String = "invalid_format",
        message: String = "Invalid format",
    ) {
        if (!regex.matches(value)) violation(field, code, message)
    }

    fun uuid(
        field: String,
        value: String,
        message: String = "Invalid UUID",
    ) {
        if (Uuid.parseOrNull(value) == null) violation(field, "invalid_uuid", message)
    }

    fun min(
        field: String,
        value: Int,
        min: Int,
        message: String = "Must be at least $min",
    ) {
        if (value < min) violation(field, "min_value", message)
    }

    fun max(
        field: String,
        value: Int,
        max: Int,
        message: String = "Must be at most $max",
    ) {
        if (value > max) violation(field, "max_value", message)
    }

    fun inRange(
        field: String,
        value: Int,
        range: IntRange,
        message: String = "Must be between ${range.first} and ${range.last}",
    ) {
        if (value !in range) violation(field, "out_of_range", message)
    }

    fun min(
        field: String,
        value: Long,
        min: Long,
        message: String = "Must be at least $min",
    ) {
        if (value < min) violation(field, "min_value", message)
    }

    fun max(
        field: String,
        value: Long,
        max: Long,
        message: String = "Must be at most $max",
    ) {
        if (value > max) violation(field, "max_value", message)
    }

    fun inRange(
        field: String,
        value: Long,
        range: LongRange,
        message: String = "Must be between ${range.first} and ${range.last}",
    ) {
        if (value !in range) violation(field, "out_of_range", message)
    }

    fun nested(prefix: String, block: ValidationScope.() -> Unit) {
        ValidationScope(prefix = qualify(prefix), target = target).block()
    }

    internal fun violations(): List<ValidationViolation> = target.toList()
}

fun validateRequest(block: ValidationScope.() -> Unit): List<ValidationViolation> {
    val scope = ValidationScope()
    scope.block()
    return scope.violations()
}

/**
 * Validates [this] and returns it when valid; otherwise short-circuits via [raise]
 * with all accumulated violations mapped through [onInvalid].
 */
context(raise: Raise<E>)
inline fun <T, E> T.validateOrRaise(
    onInvalid: (List<ValidationViolation>) -> E,
    crossinline block: ValidationScope.(T) -> Unit,
): T {
    val violations = validateRequest { block(this@validateOrRaise) }
    if (violations.isNotEmpty()) {
        raise.raise(onInvalid(violations))
    }
    return this
}
