/*
 * @component: validator
 * @module: components:common
 * @targets: common
 * @requires: none
 * @dependsOn: none
 * @docs: components/docs/validator.md
 */
package com.denchic45.template.components.validator

fun interface Condition<T> {
    fun validate(value: T): Boolean

    companion object {
        operator fun <T> invoke(predicate: (value: T) -> Boolean): Condition<T> =
            Condition { value -> predicate(value) }
    }
}

fun <T> Condition<T>.observable(
    onResult: (Boolean) -> Unit
): Condition<T> = Condition { value ->
    validate(value).also { onResult(it) }
}

fun <T> Condition<T>.observable(
    result: ValidationResult
): Condition<T> = observable { result(it) }
