package com.denchic45.template.components

import com.denchic45.template.components.util.DateFormatOptions
import com.denchic45.template.components.util.formatDate
import com.denchic45.template.components.util.formatPlural
import com.denchic45.template.components.util.formatTime
import com.denchic45.template.components.util.minusByIndex
import com.denchic45.template.components.util.move
import com.denchic45.template.components.util.plural
import com.denchic45.template.components.util.replace
import com.denchic45.template.components.util.toggle
import com.denchic45.template.components.util.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class CollectionsAndDateTimeTest {

    @Test
    fun listExtensionsWorkAsExpected() {
        assertEquals(listOf(1, 20, 3), listOf(1, 2, 3).replace(newValue = 20) { it == 2 })
        assertEquals(listOf(1, 20, 3), listOf(1, 2, 3).replace(index = 1, newValue = 20))
        assertEquals(listOf(1, 4, 3), listOf(1, 2, 3).update({ it == 2 }) { it * 2 })
        assertEquals(listOf(1, 3), listOf(1, 2, 3).minusByIndex(1))
        assertEquals(listOf(1, 2, 3, 4), listOf(1, 2, 3).toggle(4))
        assertEquals(listOf(1, 3), listOf(1, 2, 3).toggle(2))
        assertEquals(listOf("b", "c", "a"), listOf("a", "b", "c").move(0, 2))
    }

    @Test
    fun setExtensionsWorkAsExpected() {
        assertEquals(setOf(1, 2, 3), setOf(1, 2).toggle(3))
        assertEquals(setOf(1), setOf(1, 2).toggle(2))
    }

    @Test
    fun slavicPluralsSelectCorrectForm() {
        assertEquals("заметка", 1.plural("заметка", "заметки", "заметок"))
        assertEquals("заметки", 3.plural("заметка", "заметки", "заметок"))
        assertEquals("заметок", 5.plural("заметка", "заметки", "заметок"))
        assertEquals("заметок", 11.plural("заметка", "заметки", "заметок"))
        assertEquals("заметка", 21.plural("заметка", "заметки", "заметок"))
        assertEquals("5 заметок", 5.formatPlural("заметка", "заметки", "заметок"))
    }

    @Test
    fun dateTimeFormattingRespectsRelativeAndYearOptions() {
        val now = LocalDate(2026, 5, 10)
        assertEquals("09:05", LocalTime(9, 5).formatTime())
        assertEquals("Today", now.formatDate(now = now))
        assertEquals("Yesterday", LocalDate(2026, 5, 9).formatDate(now = now))
        assertEquals("Tomorrow", LocalDate(2026, 5, 11).formatDate(now = now))
        assertEquals(
            "15 May",
            LocalDate(2026, 5, 15).formatDate(DateFormatOptions(showRelative = false), now = now)
        )
        assertEquals(
            "15 May 2025",
            LocalDate(2025, 5, 15).formatDate(DateFormatOptions(showRelative = false), now = now)
        )
    }
}
