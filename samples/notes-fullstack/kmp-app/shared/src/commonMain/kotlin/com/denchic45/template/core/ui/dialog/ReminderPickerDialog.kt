package com.denchic45.template.core.ui.dialog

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
import androidx.compose.material3.Icon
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
import com.denchic45.template.core.util.formatTime
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.common_action_ok
import com.denchic45.template.resources.ic_keyboard
import com.denchic45.template.resources.ic_schedule
import com.denchic45.template.resources.note_action_add_reminder
import com.denchic45.template.resources.note_action_edit_reminder
import com.denchic45.template.resources.reminder_dialog_remove
import com.denchic45.template.resources.reminder_dialog_save
import com.denchic45.template.resources.reminder_dialog_time_title
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderPickerDialog(
    initialReminder: LocalDateTime?,
    onConfirm: (LocalDateTime) -> Unit,
    onRemove: (() -> Unit)? = null,
    onDismiss: () -> Unit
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
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis >= todayStartUtcMillis
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year >= todayDate.year
            }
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
            Column(
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Text(
                    text = stringResource(
                        if (initialReminder != null) {
                            Res.string.note_action_edit_reminder
                        } else {
                            Res.string.note_action_add_reminder
                        }
                    ),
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
                    leadingContent = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_schedule),
                            contentDescription = null
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTimePicker = true }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onRemove != null) {
                        TextButton(onClick = onRemove) {
                            Text(
                                text = stringResource(Res.string.reminder_dialog_remove),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.common_action_cancel))
                    }

                    TextButton(
                        enabled = !isInPast,
                        onClick = { onConfirm(selectedDateTime) }
                    ) {
                        Text(stringResource(Res.string.reminder_dialog_save))
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialTime = selectedTime,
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
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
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
                    text = stringResource(Res.string.reminder_dialog_time_title),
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
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            painter = painterResource(
                                if (useKeyboardInput) Res.drawable.ic_schedule else Res.drawable.ic_keyboard
                            ),
                            contentDescription = null
                        )
                    }

                    Row {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(Res.string.common_action_cancel))
                        }
                        TextButton(
                            onClick = {
                                onConfirm(LocalTime(timePickerState.hour, timePickerState.minute))
                            }
                        ) {
                            Text(stringResource(Res.string.common_action_ok))
                        }
                    }
                }
            }
        }
    }
}
