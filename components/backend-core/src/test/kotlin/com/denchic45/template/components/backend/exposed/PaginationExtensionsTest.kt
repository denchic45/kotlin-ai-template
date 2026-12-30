package com.denchic45.template.components.backend.exposed

import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class PaginationExtensionsTest {

    object FeedItemsTable : LongIdTable("feed_items") {
        val label = text("label")
        val createdAt = timestamp("created_at")
    }

    private data class FeedItem(
        val id: Long,
        val label: String,
        val createdAt: Instant,
    )

    private fun connectFreshDb(name: String): Database = Database.connect(
        url = "jdbc:h2:mem:$name;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        driver = "org.h2.Driver",
    )

    private fun seed(count: Int, base: Instant = Instant.parse("2026-01-01T00:00:00Z")) {
        SchemaUtils.create(FeedItemsTable)
        repeat(count) { idx ->
            FeedItemsTable.insert {
                it[label] = "item-${idx + 1}"
                it[createdAt] = Instant.fromEpochMilliseconds(base.toEpochMilliseconds() + idx * 1000L)
            }
        }
    }

    @Test
    fun offsetPaginationReturnsExpectedSlicesAndMetadata() {
        val db = connectFreshDb("pagination_offset_slices")
        transaction(db) {
            seed(12)

            val page1 = FeedItemsTable.selectAll().paginateOffset(
                page = 1,
                pageSize = 5,
                orderBy = arrayOf(FeedItemsTable.id to SortOrder.ASC),
            ) { it[FeedItemsTable.label] }
            assertEquals(listOf("item-1", "item-2", "item-3", "item-4", "item-5"), page1.items)
            assertEquals(12L, page1.totalCount)
            assertEquals(3, page1.totalPages)
            assertTrue(page1.hasNext)
            assertFalse(page1.hasPrevious)

            val page2 = FeedItemsTable.selectAll().paginateOffset(
                page = 2,
                pageSize = 5,
                orderBy = arrayOf(FeedItemsTable.id to SortOrder.ASC),
            ) { it[FeedItemsTable.label] }
            assertEquals(listOf("item-6", "item-7", "item-8", "item-9", "item-10"), page2.items)
            assertTrue(page2.hasNext)
            assertTrue(page2.hasPrevious)

            val page3 = FeedItemsTable.selectAll().paginateOffset(
                page = 3,
                pageSize = 5,
                orderBy = arrayOf(FeedItemsTable.id to SortOrder.ASC),
            ) { it[FeedItemsTable.label] }
            assertEquals(listOf("item-11", "item-12"), page3.items)
            assertFalse(page3.hasNext)
            assertTrue(page3.hasPrevious)

            val outOfRange = FeedItemsTable.selectAll().paginateOffset(
                page = 4,
                pageSize = 5,
                orderBy = arrayOf(FeedItemsTable.id to SortOrder.ASC),
            ) { it[FeedItemsTable.label] }
            assertTrue(outOfRange.items.isEmpty())
            assertEquals(12L, outOfRange.totalCount)
            assertFalse(outOfRange.hasNext)
            assertTrue(outOfRange.hasPrevious)
        }
    }

    @Test
    fun offsetPaginationHandlesEmptyTableAndClampsBounds() {
        val db = connectFreshDb("pagination_offset_empty")
        transaction(db) {
            SchemaUtils.create(FeedItemsTable)

            val emptyPage = FeedItemsTable.selectAll().paginateOffset(
                page = 0,
                pageSize = 0,
                maxPageSize = 50,
            ) { it[FeedItemsTable.label] }
            assertTrue(emptyPage.items.isEmpty())
            assertEquals(1, emptyPage.page)
            assertEquals(1, emptyPage.pageSize)
            assertEquals(0L, emptyPage.totalCount)
            assertEquals(0, emptyPage.totalPages)

            val clampedMax = FeedItemsTable.selectAll().paginateOffset(
                page = -5,
                pageSize = 10_000,
                maxPageSize = 100,
            ) { it[FeedItemsTable.label] }
            assertEquals(1, clampedMax.page)
            assertEquals(100, clampedMax.pageSize)
        }
    }

    @Test
    fun cursorPaginationDescendingHandlesTieTimestampsStably() {
        val db = connectFreshDb("pagination_cursor_desc")
        val sameTs = Instant.parse("2026-03-01T12:00:00Z")
        val earlierTs = Instant.parse("2026-03-01T11:59:00Z")

        transaction(db) {
            SchemaUtils.create(FeedItemsTable)
            FeedItemsTable.insert {
                it[label] = "old"
                it[createdAt] = earlierTs
            }
            repeat(5) { idx ->
                FeedItemsTable.insert {
                    it[label] = "tie-${idx + 1}"
                    it[createdAt] = sameTs
                }
            }

            val collected = mutableListOf<FeedItem>()
            var cursor: String? = null
            var pages = 0

            do {
                val page = FeedItemsTable.selectAll().paginateByTimestampCursor(
                    timestampColumn = FeedItemsTable.createdAt,
                    idTable = FeedItemsTable,
                    pageSize = 2,
                    cursor = cursor,
                    order = SortOrder.DESC,
                    parseId = { it.toLongOrNull() },
                    cursorOf = { TimestampCursor(it.createdAt, it.id.toString()) },
                ) { row ->
                    FeedItem(
                        id = row[FeedItemsTable.id].value,
                        label = row[FeedItemsTable.label],
                        createdAt = row[FeedItemsTable.createdAt],
                    )
                }
                collected += page.items
                cursor = page.nextCursor
                pages++
                if (!page.hasMore) assertNull(page.nextCursor)
            } while (cursor != null)

            assertEquals(3, pages)
            assertEquals(
                listOf("tie-5", "tie-4", "tie-3", "tie-2", "tie-1", "old"),
                collected.map { it.label },
            )
            assertEquals(6, collected.map { it.id }.toSet().size)
        }
    }

    @Test
    fun cursorPaginationAscendingTraversesAllItemsInOrder() {
        val db = connectFreshDb("pagination_cursor_asc")
        transaction(db) {
            seed(5)

            val collected = mutableListOf<String>()
            var cursor: String? = null
            do {
                val page = FeedItemsTable.selectAll().paginateByTimestampCursor(
                    timestampColumn = FeedItemsTable.createdAt,
                    idTable = FeedItemsTable,
                    pageSize = 2,
                    cursor = cursor,
                    order = SortOrder.ASC,
                    parseId = { it.toLongOrNull() },
                    cursorOf = { TimestampCursor(it.createdAt, it.id.toString()) },
                ) { row ->
                    FeedItem(
                        id = row[FeedItemsTable.id].value,
                        label = row[FeedItemsTable.label],
                        createdAt = row[FeedItemsTable.createdAt],
                    )
                }
                collected += page.items.map { it.label }
                cursor = page.nextCursor
            } while (cursor != null)

            assertEquals(listOf("item-1", "item-2", "item-3", "item-4", "item-5"), collected)
        }
    }

    @Test
    fun cursorDecodeAndValidationRejectMalformedInput() {
        assertNull(TimestampCursor.decode(""))
        assertNull(TimestampCursor.decode("not-base64!!!"))
        assertNull(TimestampCursor.decode("MTIz")) // no separator

        val db = connectFreshDb("pagination_cursor_invalid")
        transaction(db) {
            seed(1)
            assertThrows<IllegalArgumentException> {
                FeedItemsTable.selectAll().paginateByTimestampCursor(
                    timestampColumn = FeedItemsTable.createdAt,
                    idTable = FeedItemsTable,
                    pageSize = 10,
                    cursor = "invalid!!!",
                    parseId = { it.toLongOrNull() },
                    cursorOf = { TimestampCursor(it.createdAt, it.id.toString()) },
                ) { row ->
                    FeedItem(
                        id = row[FeedItemsTable.id].value,
                        label = row[FeedItemsTable.label],
                        createdAt = row[FeedItemsTable.createdAt],
                    )
                }
            }
        }
    }
}
