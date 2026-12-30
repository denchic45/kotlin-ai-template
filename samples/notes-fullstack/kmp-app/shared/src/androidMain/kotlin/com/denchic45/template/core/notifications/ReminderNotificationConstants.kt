package com.denchic45.template.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object ReminderNotificationConstants {
    const val CHANNEL_ID = "note_reminders"
    const val CHANNEL_NAME = "Note reminders"
    const val CHANNEL_DESCRIPTION = "Notifications for scheduled note reminders"

    const val EXTRA_NOTE_ID = "extra_note_id"
    const val EXTRA_NOTE_TITLE = "extra_note_title"

    const val PREFS_NAME = "reminder_alarms"
    const val KEY_SCHEDULED_IDS = "scheduled_note_ids"
}

internal fun ensureReminderChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(ReminderNotificationConstants.CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                ReminderNotificationConstants.CHANNEL_ID,
                ReminderNotificationConstants.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = ReminderNotificationConstants.CHANNEL_DESCRIPTION
            }
            manager.createNotificationChannel(channel)
        }
    }
}

internal fun removeScheduledAlarmId(context: Context, noteId: String) {
    val prefs = context.getSharedPreferences(ReminderNotificationConstants.PREFS_NAME, Context.MODE_PRIVATE)
    val current = prefs.getStringSet(ReminderNotificationConstants.KEY_SCHEDULED_IDS, emptySet())
        .orEmpty()
        .toMutableSet()
    if (current.remove(noteId)) {
        prefs.edit().putStringSet(ReminderNotificationConstants.KEY_SCHEDULED_IDS, current).apply()
    }
}
