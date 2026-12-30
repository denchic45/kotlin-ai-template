/*
 * @component: validator
 * @module: components:common
 * @targets: common
 * @requires: none
 * @dependsOn: none
 * @docs: components/docs/validator.md
 */
package com.denchic45.template.components.validator

/**
 * Evaluates the predicate on every element without short-circuiting.
 * Returns `true` if at least one element matches.
 */
inline fun <T> Iterable<T>.anyEach(predicate: (T) -> Boolean): Boolean {
    return fold(false) { acc, element -> predicate(element) or acc }
}

/**
 * Evaluates the predicate on every element without short-circuiting.
 * Returns `true` if all elements match.
 */
inline fun <T> Iterable<T>.allEach(predicate: (T) -> Boolean): Boolean {
    return fold(true) { acc, element -> predicate(element) and acc }
}
