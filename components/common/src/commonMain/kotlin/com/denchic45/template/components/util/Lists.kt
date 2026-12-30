/*
 * @component: collections-datetime-ext
 * @module: components:common
 * @targets: common
 * @requires: none
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.util

fun <T> List<T>.replace(newValue: T, predicate: (T) -> Boolean): List<T> =
    map { if (predicate(it)) newValue else it }

fun <T> List<T>.replace(index: Int, newValue: T): List<T> =
    toMutableList().apply { set(index, newValue) }

fun <T> List<T>.update(predicate: (T) -> Boolean, transform: (T) -> T): List<T> =
    map { if (predicate(it)) transform(it) else it }

fun <T> List<T>.minusByIndex(index: Int): List<T> =
    toMutableList().apply { removeAt(index) }

fun <T> List<T>.toggle(item: T): List<T> =
    if (contains(item)) this - item else this + item

fun <T> List<T>.move(fromIndex: Int, toIndex: Int): List<T> {
    if (fromIndex == toIndex) return this
    return toMutableList().apply {
        add(toIndex, removeAt(fromIndex))
    }
}
