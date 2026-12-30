package com.denchic45.template.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class AndroidReminderScheduler(
    private val context: Context
) : ReminderScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val prefs
        get() = context.getSharedPreferences(ReminderNotificationConstants.PREFS_NAME, Context.MODE_PRIVATE)

    override fun schedule(noteId: NoteId, title: String, triggerAt: LocalDateTime) {
        val triggerMillis = triggerAt
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds()

        if (triggerMillis <= System.currentTimeMillis()) {
            cancel(noteId)
            return
        }

        ensureReminderChannel(context)

        val pendingIntent = createPendingIntent(
            noteIdValue = noteId.value.toString(),
            title = title
        )

        val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canScheduleExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }

        addScheduledId(noteId.value.toString())
    }

    override fun cancel(noteId: NoteId) {
        val id = noteId.value.toString()
        val pendingIntent = createPendingIntent(noteIdValue = id, title = null)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        removeScheduledAlarmId(context, id)
    }

    override fun cancelAll() {
        val ids = prefs.getStringSet(ReminderNotificationConstants.KEY_SCHEDULED_IDS, emptySet())
            .orEmpty()
            .toList()

        ids.forEach { id ->
            val pendingIntent = createPendingIntent(noteIdValue = id, title = null)
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        prefs.edit().remove(ReminderNotificationConstants.KEY_SCHEDULED_IDS).apply()
    }

    override fun rescheduleAll(notes: List<NoteResponse>) {
        cancelAll()
        notes.forEach { note ->
            val reminder = note.reminder
            if (reminder != null && !note.isArchived && !note.isDeleted) {
                schedule(
                    noteId = note.id,
                    title = note.title,
                    triggerAt = reminder
                )
            }
        }
    }

    private fun createPendingIntent(noteIdValue: String, title: String?): PendingIntent {
        val intent = Intent(context, ReminderNotificationReceiver::class.java).apply {
            putExtra(ReminderNotificationConstants.EXTRA_NOTE_ID, noteIdValue)
            if (title != null) {
                putExtra(ReminderNotificationConstants.EXTRA_NOTE_TITLE, title)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            noteIdValue.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun addScheduledId(noteId: String) {
        val current = prefs.getStringSet(ReminderNotificationConstants.KEY_SCHEDULED_IDS, emptySet())
            .orEmpty()
            .toMutableSet()
        current.add(noteId)
        prefs.edit().putStringSet(ReminderNotificationConstants.KEY_SCHEDULED_IDS, current).apply()
    }
}
