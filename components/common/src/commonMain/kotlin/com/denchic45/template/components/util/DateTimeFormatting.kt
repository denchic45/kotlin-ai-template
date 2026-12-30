/*
 * @component: collections-datetime-ext
 * @module: components:common
 * @targets: common
 * @requires: kotlinx-datetime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.util

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class DateFormatOptions(
    val showRelative: Boolean = true,
    val showYearIfDifferent: Boolean = true,
    val includeDayOfWeek: Boolean = false,
    val capitalize: Boolean = true,
    val timeZone: TimeZone = TimeZone.currentSystemDefault()
)

/**
 * UI-free label provider for localized date formatting.
 * Compose wrappers in `components:compose` can map `StringResource` entries to [DateTimeLabels].
 */
interface DateTimeLabels {
    val today: String
    val yesterday: String
    val tomorrow: String
    val yearSuffix: String
    fun monthName(month: Month): String
    fun weekDayName(day: DayOfWeek): String

    companion object {
        val English: DateTimeLabels = object : DateTimeLabels {
            override val today: String = "today"
            override val yesterday: String = "yesterday"
            override val tomorrow: String = "tomorrow"
            override val yearSuffix: String = ""

            override fun monthName(month: Month): String = when (month) {
                Month.JANUARY -> "January"
                Month.FEBRUARY -> "February"
                Month.MARCH -> "March"
                Month.APRIL -> "April"
                Month.MAY -> "May"
                Month.JUNE -> "June"
                Month.JULY -> "July"
                Month.AUGUST -> "August"
                Month.SEPTEMBER -> "September"
                Month.OCTOBER -> "October"
                Month.NOVEMBER -> "November"
                Month.DECEMBER -> "December"
            }

            override fun weekDayName(day: DayOfWeek): String = when (day) {
                DayOfWeek.MONDAY -> "Monday"
                DayOfWeek.TUESDAY -> "Tuesday"
                DayOfWeek.WEDNESDAY -> "Wednesday"
                DayOfWeek.THURSDAY -> "Thursday"
                DayOfWeek.FRIDAY -> "Friday"
                DayOfWeek.SATURDAY -> "Saturday"
                DayOfWeek.SUNDAY -> "Sunday"
            }
        }
    }
}

fun LocalTime.formatTime(): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

fun Long.formatDateTime(
    options: DateFormatOptions = DateFormatOptions(),
    includeTime: Boolean = true,
    labels: DateTimeLabels = DateTimeLabels.English,
    now: LocalDate = Clock.System.now().toLocalDateTime(options.timeZone).date
): String = Instant.fromEpochMilliseconds(this)
    .toLocalDateTime(options.timeZone)
    .formatDateTime(options = options, includeTime = includeTime, labels = labels, now = now)

fun LocalDateTime.formatDateTime(
    options: DateFormatOptions = DateFormatOptions(),
    includeTime: Boolean = true,
    labels: DateTimeLabels = DateTimeLabels.English,
    now: LocalDate = Clock.System.now().toLocalDateTime(options.timeZone).date
): String {
    val dateStr = date.formatDate(options = options, labels = labels, now = now)
    if (!includeTime) return dateStr
    return "$dateStr, ${time.formatTime()}"
}

fun LocalDate.formatDate(
    options: DateFormatOptions = DateFormatOptions(),
    labels: DateTimeLabels = DateTimeLabels.English,
    now: LocalDate = Clock.System.now().toLocalDateTime(options.timeZone).date
): String {
    if (options.showRelative) {
        val relative = when (now.daysUntil(this)) {
            0 -> labels.today
            -1 -> labels.yesterday
            1 -> labels.tomorrow
            else -> null
        }
        if (relative != null) {
            return if (options.capitalize) {
                relative.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            } else {
                relative
            }
        }
    }

    var result = "$day ${labels.monthName(month)}"

    if (options.showYearIfDifferent && year != now.year) {
        result += if (labels.yearSuffix.isNotBlank()) " $year ${labels.yearSuffix}" else " $year"
    }

    if (options.includeDayOfWeek) {
        result += ", ${labels.weekDayName(dayOfWeek)}"
    }

    return if (options.capitalize) {
        result.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    } else {
        result
    }
}
