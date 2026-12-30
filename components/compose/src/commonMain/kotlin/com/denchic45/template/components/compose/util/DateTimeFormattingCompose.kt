/*
 * @component: datetime-formatting-compose
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-runtime, kotlinx-datetime
 * @dependsOn: collections-datetime-ext
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.denchic45.template.components.util.DateFormatOptions
import com.denchic45.template.components.util.DateTimeLabels
import com.denchic45.template.components.util.formatDate
import com.denchic45.template.components.util.formatDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Composable
fun LocalDate.formatDateCompose(
    options: DateFormatOptions = DateFormatOptions(),
    labels: DateTimeLabels = DateTimeLabels.English,
): String {
    val now = remember(options.timeZone) {
        Clock.System.now().toLocalDateTime(options.timeZone).date
    }
    return formatDate(options = options, labels = labels, now = now)
}

@Composable
fun LocalDateTime.formatDateTimeCompose(
    options: DateFormatOptions = DateFormatOptions(),
    includeTime: Boolean = true,
    labels: DateTimeLabels = DateTimeLabels.English,
): String {
    val now = remember(options.timeZone) {
        Clock.System.now().toLocalDateTime(options.timeZone).date
    }
    return formatDateTime(options = options, includeTime = includeTime, labels = labels, now = now)
}
