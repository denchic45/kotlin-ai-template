/*
 * @component: dialogs
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-material3, compose-ui, kotlinx-datetime
 * @dependsOn: collections-datetime-ext
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.dialog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.denchic45.template.components.util.formatTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class ReminderDialogLabels(
    val addTitle: String = "Add reminder",
    val editTitle: String = "Edit reminder",
    val timeTitle: String = "Select time",
    val save: String = "Save",
    val cancel: String = "Cancel",
    val remove: String = "Remove",
    val ok: String = "OK",
    val keyboardInputLabel: String = "Input",
    val clockInputLabel: String = "Clock",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderPickerDialog(
    initialReminder: LocalDateTime?,
    onConfirm: (LocalDateTime) -> Unit,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
    labels: ReminderDialogLabels = ReminderDialogLabels(),
    timeIcon: (@Composable () -> Unit)? = null,
    toggleInputIcon: (@Composable (useKeyboard: Boolean) -> Unit)? = null,
) {
    val timeZone = remember { TimeZone.currentSystemDefault() }
    val now = remember { Clock.System.now().toLocalDateTime(timeZone) }
    val todayDate = now.date
    val todayStartUtcMillis = remember(todayDate) {
        todayDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    }
    val defaultDateTime = remember(now) {
        val defaultDate = if (now.hour == 23) now.date.plus(1, DateTimeUnit.DAY) else now.date
        val defaultTime = LocalTime(hour = (now.hour + 1) % 24, minute = 0)
        LocalDateTime(defaultDate, defaultTime)
    }

    val initialDate = initialReminder?.date ?: defaultDateTime.date
    val initialMillis = remember(initialDate) {
        initialDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    }

    val selectableDates = remember(todayStartUtcMillis, todayDate.year) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis >= todayStartUtcMillis

            override fun isSelectableYear(year: Int): Boolean =
                year >= todayDate.year
        }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = selectableDates
    )
    var selectedTime by remember(initialReminder) {
        mutableStateOf(initialReminder?.time ?: defaultDateTime.time)
    }
    var showTimePicker by remember { mutableStateOf(false) }

    val selectedDate: LocalDate = datePickerState.selectedDateMillis
        ?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date }
        ?: initialDate
    val selectedDateTime = LocalDateTime(selectedDate, selectedTime)
    val isInPast = selectedDateTime < Clock.System.now().toLocalDateTime(timeZone)

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation
        ) {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                Text(
                    text = if (initialReminder != null) labels.editTitle else labels.addTitle,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp)
                )

                DatePicker(
                    state = datePickerState,
                    title = null,
                    headline = null,
                    showModeToggle = false,
                    colors = DatePickerDefaults.colors(containerColor = Color.Transparent)
                )

                ListItem(
                    headlineContent = {
                        Text(
                            text = selectedTime.formatTime(),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    leadingContent = timeIcon,
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTimePicker = true }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (initialReminder != null && onRemove != null) {
                        TextButton(onClick = onRemove) {
                            Text(labels.remove, color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    TextButton(onClick = onDismiss) {
                        Text(labels.cancel)
                    }

                    TextButton(
                        enabled = !isInPast,
                        onClick = { onConfirm(selectedDateTime) }
                    ) {
                        Text(labels.save)
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialTime = selectedTime,
            labels = labels,
            toggleInputIcon = toggleInputIcon,
            onConfirm = { newTime ->
                selectedTime = newTime
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimePickerDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    labels: ReminderDialogLabels = ReminderDialogLabels(),
    toggleInputIcon: (@Composable (useKeyboard: Boolean) -> Unit)? = null,
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = labels.timeTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                )

                if (useKeyboardInput) {
                    TimeInput(state = timePickerState)
                } else {
                    TimePicker(state = timePickerState)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (toggleInputIcon != null) {
                        IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                            toggleInputIcon(useKeyboardInput)
                        }
                    } else {
                        TextButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                            Text(if (useKeyboardInput) labels.clockInputLabel else labels.keyboardInputLabel)
                        }
                    }

                    Row {
                        TextButton(onClick = onDismiss) {
                            Text(labels.cancel)
                        }
                        TextButton(
                            onClick = {
                                onConfirm(LocalTime(timePickerState.hour, timePickerState.minute))
                            }
                        ) {
                            Text(labels.ok)
                        }
                    }
                }
            }
        }
    }
}
