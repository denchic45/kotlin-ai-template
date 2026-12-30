/*
 * @component: exposed-query-filters
 * @module: components:backend-core
 * @targets: jvm
 * @requires: exposed-core, exposed-jdbc
 * @dependsOn: exposed-extensions
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.exposed

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.ExpressionWithColumnType
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.Query

/** Adds [predicate] with `AND` when [condition] is `true`. */
fun Query.andWhereIf(
    condition: Boolean,
    predicate: () -> Op<Boolean>,
): Query {
    if (!condition) return this
    val op = predicate()
    return adjustWhere {
        if (this == null) op else this and op
    }
}

/** Adds [predicate] with `AND` when [value] is non-null. */
fun <T : Any> Query.andWhereNotNull(
    value: T?,
    predicate: (T) -> Op<Boolean>,
): Query {
    if (value == null) return this
    val op = predicate(value)
    return adjustWhere {
        if (this == null) op else this and op
    }
}

/**
 * Adds a case-insensitive substring match (`ILIKE '%query%'`) across [columns] joined with `OR`
 * when [query] is non-null and not blank.
 */
fun Query.ilikeIfNotBlank(
    query: String?,
    vararg columns: ExpressionWithColumnType<String>,
): Query {
    val trimmed = query?.trim()
    if (trimmed.isNullOrEmpty() || columns.isEmpty()) return this
    val pattern = "%$trimmed%"
    val matchOp = columns
        .map { it ilike pattern }
        .reduce { acc, op -> acc or op }
    return adjustWhere {
        if (this == null) matchOp else this and matchOp
    }
}

/** Adds `column IN (values)` with `AND` when [values] is non-null and non-empty. */
fun <T : Any> Query.inListIfNotEmpty(
    column: Column<T>,
    values: Collection<T>?,
): Query {
    if (values.isNullOrEmpty()) return this
    val op = column inList values
    return adjustWhere {
        if (this == null) op else this and op
    }
}

/**
 * Applies deterministic ordering by [primary] and [tieBreaker] using the same [direction].
 * For queries rooted on an [IdTable], [tieBreaker] defaults automatically to the table's `id` column.
 */
fun Query.applyOrderBy(
    primary: Expression<*>,
    direction: SortOrder = SortOrder.DESC,
    tieBreaker: Expression<*>? = (set as? IdTable<*>)?.id,
): Query = if (tieBreaker != null && tieBreaker != primary) {
    orderBy(primary to direction, tieBreaker to direction)
} else {
    orderBy(primary to direction)
}
