package com.denchic45.template.components.backend.exposed

import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class QueryFilterExtensionsTest {

    object FilterItemsTable : LongIdTable("filter_items") {
        val title = text("title")
        val content = text("content")
        val category = text("category")
        val pinned = bool("pinned").default(false)
        val createdAt = timestamp("created_at")
    }

    private fun connectAndSeed(dbName: String): Database {
        val db = Database.connect(
            url = "jdbc:h2:mem:$dbName;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
            driver = "org.h2.Driver",
        )
        val sameTs = Instant.parse("2026-04-01T10:00:00Z")
        val olderTs = Instant.parse("2026-04-01T09:00:00Z")
        transaction(db) {
            SchemaUtils.create(FilterItemsTable)
            FilterItemsTable.insert {
                it[title] = "Kotlin Ktor"
                it[content] = "Backend guide"
                it[category] = "tech"
                it[pinned] = true
                it[createdAt] = olderTs
            }
            FilterItemsTable.insert {
                it[title] = "Compose Multiplatform"
                it[content] = "Kotlin UI"
                it[category] = "tech"
                it[pinned] = false
                it[createdAt] = sameTs
            }
            FilterItemsTable.insert {
                it[title] = "Groceries"
                it[content] = "Buy coffee"
                it[category] = "life"
                it[pinned] = true
                it[createdAt] = sameTs
            }
            FilterItemsTable.insert {
                it[title] = "Work notes"
                it[content] = "Sprint plan"
                it[category] = "work"
                it[pinned] = false
                it[createdAt] = sameTs
            }
        }
        return db
    }

    @Test
    fun emptyAndNullFiltersLeaveAllRowsUntouched() {
        val db = connectAndSeed("query_filters_empty")
        transaction(db) {
            val count = FilterItemsTable
                .selectAll()
                .andWhereIf(false) { FilterItemsTable.pinned eq true }
                .andWhereNotNull<String>(null) { FilterItemsTable.category eq it }
                .ilikeIfNotBlank("   ", FilterItemsTable.title, FilterItemsTable.content)
                .inListIfNotEmpty(FilterItemsTable.category, emptyList())
                .count()
            assertEquals(4L, count)
        }
    }

    @Test
    fun combinedFiltersNarrowResultsAccurately() {
        val db = connectAndSeed("query_filters_combined")
        transaction(db) {
            val rows = FilterItemsTable
                .selectAll()
                .andWhereIf(true) { FilterItemsTable.pinned eq true }
                .andWhereNotNull("tech") { FilterItemsTable.category eq it }
                .ilikeIfNotBlank("kotlin", FilterItemsTable.title, FilterItemsTable.content)
                .inListIfNotEmpty(FilterItemsTable.category, listOf("tech", "work"))
                .map { it[FilterItemsTable.title] }
            assertEquals(listOf("Kotlin Ktor"), rows)

            val searchAcrossColumns = FilterItemsTable
                .selectAll()
                .ilikeIfNotBlank("KOTLIN", FilterItemsTable.title, FilterItemsTable.content)
                .applyOrderBy(FilterItemsTable.id, SortOrder.ASC)
                .map { it[FilterItemsTable.title] }
            assertEquals(listOf("Kotlin Ktor", "Compose Multiplatform"), searchAcrossColumns)
        }
    }

    @Test
    fun orderByStableAutoResolvesIdTieBreakerAndDeduplicatesPrimaryId() {
        val db = connectAndSeed("query_filters_sort")
        transaction(db) {
            val descTitles = FilterItemsTable
                .selectAll()
                .applyOrderBy(FilterItemsTable.createdAt, SortOrder.DESC)
                .map { it[FilterItemsTable.title] }
            assertEquals(
                listOf("Work notes", "Groceries", "Compose Multiplatform", "Kotlin Ktor"),
                descTitles,
            )

            val ascTitles = FilterItemsTable
                .selectAll()
                .applyOrderBy(FilterItemsTable.createdAt, SortOrder.ASC)
                .map { it[FilterItemsTable.title] }
            assertEquals(
                listOf("Kotlin Ktor", "Compose Multiplatform", "Groceries", "Work notes"),
                ascTitles,
            )

            val byIdOnly = FilterItemsTable
                .selectAll()
                .applyOrderBy(FilterItemsTable.id, SortOrder.ASC)
                .map { it[FilterItemsTable.id].value }
            assertEquals(listOf(1L, 2L, 3L, 4L), byIdOnly)
        }
    }
}
