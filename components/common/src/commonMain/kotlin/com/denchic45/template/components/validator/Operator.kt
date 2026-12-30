/*
 * @component: validator
 * @module: components:common
 * @targets: common
 * @requires: none
 * @dependsOn: none
 * @docs: components/docs/validator.md
 */
package com.denchic45.template.components.validator

fun interface Operator<T> {
    operator fun invoke(items: List<T>, predicate: (T) -> Boolean): Boolean

    companion object {
        /** Short-circuit AND: stops at the first failure. */
        fun <T> all(): Operator<T> = Operator { list, predicate -> list.all(predicate) }

        /** Short-circuit OR: stops at the first success. */
        fun <T> any(): Operator<T> = Operator { list, predicate -> list.any(predicate) }

        /** Full-execution AND: evaluates every check so all error callbacks fire. */
        fun <T> allEach(): Operator<T> = Operator { items, predicate -> items.allEach(predicate) }

        /** Full-execution OR: evaluates every check; returns true if any passes. */
        fun <T> anyEach(): Operator<T> = Operator { items, predicate -> items.anyEach(predicate) }
    }
}

fun <T> List<Condition<T>>.validate(value: T, operator: Operator<Condition<T>>): Boolean {
    return operator(this) { it.validate(value) }
}

fun List<Validator>.validate(operator: Operator<Validator>): Boolean {
    return operator(this) { it.validate() }
}
