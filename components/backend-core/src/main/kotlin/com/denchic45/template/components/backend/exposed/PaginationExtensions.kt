/*
 * @component: exposed-pagination
 * @module: components:backend-core
 * @targets: jvm
 * @requires: exposed-core, exposed-jdbc, kotlinx-datetime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.exposed

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.GreaterOp
import org.jetbrains.exposed.v1.core.LessOp
import org.jetbrains.exposed.v1.core.QueryParameter
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.Query
import java.util.Base64
import kotlin.time.Instant

data class OffsetPage<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Long,
) {
    val totalPages: Int
        get() = if (pageSize <= 0 || totalCount <= 0L) {
            0
        } else {
            ((totalCount + pageSize - 1L) / pageSize).toInt()
        }

    val hasNext: Boolean
        get() = page.toLong() * pageSize < totalCount

    val hasPrevious: Boolean
        get() = page > 1

    fun <R> map(transform: (T) -> R): OffsetPage<R> = OffsetPage(
        items = items.map(transform),
        page = page,
        pageSize = pageSize,
        totalCount = totalCount,
    )
}

data class CursorPage<T>(
    val items: List<T>,
    val nextCursor: String?,
    val hasMore: Boolean = nextCursor != null,
) {
    fun <R> map(transform: (T) -> R): CursorPage<R> = CursorPage(
        items = items.map(transform),
        nextCursor = nextCursor,
        hasMore = hasMore,
    )
}

/**
 * Opaque URL-safe Base64 cursor for stable keyset pagination on `(timestamp, id)`.
 */
data class TimestampCursor(
    val timestamp: Instant,
    val id: String,
) {
    fun encode(): String {
        val raw = "${timestamp.toEpochMilliseconds()}|$id"
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray(Charsets.UTF_8))
    }

    companion object {
        fun decode(encoded: String): TimestampCursor? {
            if (encoded.isBlank()) return null
            return try {
                val decoded = String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)
                val separator = decoded.indexOf('|')
                if (separator <= 0 || separator == decoded.lastIndex) return null
                val epochMs = decoded.substring(0, separator).toLongOrNull() ?: return null
                val id = decoded.substring(separator + 1)
                if (id.isEmpty()) return null
                TimestampCursor(
                    timestamp = Instant.fromEpochMilliseconds(epochMs),
                    id = id,
                )
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
}

/**
 * Executes 1-based offset pagination against this Exposed [Query], returning items and [OffsetPage.totalCount].
 */
fun <T> Query.paginateOffset(
    page: Int,
    pageSize: Int,
    maxPageSize: Int = 100,
    orderBy: Array<out Pair<Expression<*>, SortOrder>> = emptyArray(),
    mapper: (ResultRow) -> T,
): OffsetPage<T> {
    val safePage = page.coerceAtLeast(1)
    val safePageSize = pageSize.coerceIn(1, maxPageSize)
    val offset = (safePage - 1L) * safePageSize

    val totalCount = count()
    if (offset >= totalCount) {
        return OffsetPage(
            items = emptyList(),
            page = safePage,
            pageSize = safePageSize,
            totalCount = totalCount,
        )
    }

    if (orderBy.isNotEmpty()) {
        orderBy(*orderBy)
    }

    val items = limit(safePageSize).offset(offset).map(mapper)
    return OffsetPage(
        items = items,
        page = safePage,
        pageSize = safePageSize,
        totalCount = totalCount,
    )
}

/**
 * Executes stable keyset/cursor pagination on `(timestampColumn, idColumn)`.
 * Ties on [timestampColumn] are resolved deterministically by [idColumn].
 *
 * Throws [IllegalArgumentException] when a non-null [cursor] cannot be decoded or parsed by [parseId].
 */
fun <ID : Comparable<ID>, T> Query.paginateByTimestampCursor(
    timestampColumn: Column<Instant>,
    idColumn: Column<ID>,
    pageSize: Int,
    cursor: String? = null,
    order: SortOrder = SortOrder.DESC,
    maxPageSize: Int = 100,
    parseId: (String) -> ID?,
    cursorOf: (T) -> TimestampCursor,
    mapper: (ResultRow) -> T,
): CursorPage<T> {
    val safePageSize = pageSize.coerceIn(1, maxPageSize)

    if (cursor != null) {
        val decoded = TimestampCursor.decode(cursor)
            ?: throw IllegalArgumentException("Invalid pagination cursor")
        val parsedId = parseId(decoded.id)
            ?: throw IllegalArgumentException("Invalid pagination cursor id")

        val cursorPredicate = when (order) {
            SortOrder.DESC, SortOrder.DESC_NULLS_FIRST, SortOrder.DESC_NULLS_LAST ->
                (timestampColumn less decoded.timestamp) or
                    ((timestampColumn eq decoded.timestamp) and (idColumn less parsedId))
            SortOrder.ASC, SortOrder.ASC_NULLS_FIRST, SortOrder.ASC_NULLS_LAST ->
                (timestampColumn greater decoded.timestamp) or
                    ((timestampColumn eq decoded.timestamp) and (idColumn greater parsedId))
        }

        adjustWhere {
            if (this == null) cursorPredicate else this and cursorPredicate
        }
    }

    orderBy(timestampColumn to order, idColumn to order)
    val rows = limit(safePageSize + 1).map(mapper)
    val hasMore = rows.size > safePageSize
    val items = if (hasMore) rows.take(safePageSize) else rows
    val nextCursor = if (hasMore) cursorOf(items.last()).encode() else null

    return CursorPage(
        items = items,
        nextCursor = nextCursor,
        hasMore = hasMore,
    )
}

/**
 * Convenience overload for Exposed [IdTable] (`LongIdTable`, `UuidTable`, etc.),
 * comparing [IdTable.id] (`Column<EntityID<ID>>`) deterministically alongside [timestampColumn].
 */
fun <ID : Any, T> Query.paginateByTimestampCursor(
    timestampColumn: Column<Instant>,
    idTable: IdTable<ID>,
    pageSize: Int,
    cursor: String? = null,
    order: SortOrder = SortOrder.DESC,
    maxPageSize: Int = 100,
    parseId: (String) -> ID?,
    cursorOf: (T) -> TimestampCursor,
    mapper: (ResultRow) -> T,
): CursorPage<T> {
    val safePageSize = pageSize.coerceIn(1, maxPageSize)
    val idColumn = idTable.id

    if (cursor != null) {
        val decoded = TimestampCursor.decode(cursor)
            ?: throw IllegalArgumentException("Invalid pagination cursor")
        val parsedId = parseId(decoded.id)
            ?: throw IllegalArgumentException("Invalid pagination cursor id")
        val entityId = EntityID(parsedId, idTable)
        val idParam = QueryParameter(entityId, idColumn.columnType)

        val cursorPredicate = when (order) {
            SortOrder.DESC, SortOrder.DESC_NULLS_FIRST, SortOrder.DESC_NULLS_LAST ->
                (timestampColumn less decoded.timestamp) or
                    ((timestampColumn eq decoded.timestamp) and LessOp(idColumn, idParam))
            SortOrder.ASC, SortOrder.ASC_NULLS_FIRST, SortOrder.ASC_NULLS_LAST ->
                (timestampColumn greater decoded.timestamp) or
                    ((timestampColumn eq decoded.timestamp) and GreaterOp(idColumn, idParam))
        }

        adjustWhere {
            if (this == null) cursorPredicate else this and cursorPredicate
        }
    }

    orderBy(timestampColumn to order, idColumn to order)
    val rows = limit(safePageSize + 1).map(mapper)
    val hasMore = rows.size > safePageSize
    val items = if (hasMore) rows.take(safePageSize) else rows
    val nextCursor = if (hasMore) cursorOf(items.last()).encode() else null

    return CursorPage(
        items = items,
        nextCursor = nextCursor,
        hasMore = hasMore,
    )
}
