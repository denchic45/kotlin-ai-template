/*
 * @component: collections-datetime-ext
 * @module: components:common
 * @targets: common
 * @requires: none
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.util

import kotlin.math.abs

/**
 * Returns the Slavic 3-form plural noun for the given count.
 * - [one]: 1, 21, 31...
 * - [few]: 2-4, 22-24...
 * - [many]: 0, 5-19, 100...
 */
fun Long.plural(one: String, few: String, many: String): String {
    val n = abs(this) % 100
    val n1 = n % 10
    return when {
        n in 11..19 -> many
        n1 in 2..4 -> few
        n1 == 1L -> one
        else -> many
    }
}

fun Int.plural(one: String, few: String, many: String): String =
    toLong().plural(one, few, many)

fun Long.formatPlural(one: String, few: String, many: String): String =
    "$this ${plural(one, few, many)}"

fun Int.formatPlural(one: String, few: String, many: String): String =
    "$this ${plural(one, few, many)}"
