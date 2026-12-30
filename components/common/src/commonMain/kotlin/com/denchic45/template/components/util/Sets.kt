/*
 * @component: collections-datetime-ext
 * @module: components:common
 * @targets: common
 * @requires: none
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.util

fun <T> Set<T>.toggle(item: T): Set<T> =
    if (contains(item)) this - item else this + item

fun <T> MutableSet<T>.toggle(item: T) {
    if (contains(item)) remove(item) else add(item)
}

inline fun <reified T : Enum<T>> Set<T>.clearedIfFull(): Set<T> =
    if (size == enumValues<T>().size) emptySet() else this

inline fun <reified T : Enum<T>> MutableSet<T>.clearIfFull() {
    if (size == enumValues<T>().size) clear()
}
