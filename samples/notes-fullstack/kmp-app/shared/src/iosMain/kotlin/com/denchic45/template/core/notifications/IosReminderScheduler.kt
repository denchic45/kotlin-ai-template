package com.denchic45.template.core.notifications

import co.touchlab.kermit.Logger
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.time.Clock

class IosReminderScheduler : ReminderScheduler {

    private val logger = Logger.withTag("IosReminderScheduler")
    private val center: UNUserNotificationCenter
        get() = UNUserNotificationCenter.currentNotificationCenter()

    override fun schedule(noteId: NoteId, title: String, triggerAt: LocalDateTime) {
        val triggerInstant = triggerAt.toInstant(TimeZone.currentSystemDefault())
        if (triggerInstant <= Clock.System.now()) {
            cancel(noteId)
            return
        }

        val content = UNMutableNotificationContent().apply {
            setTitle(title.ifBlank { "Reminder" })
            setSound(UNNotificationSound.defaultSound)
        }

        val components = NSDateComponents().apply {
            year = triggerAt.year.toLong()
            month = triggerAt.month.number.toLong()
            day = triggerAt.day.toLong()
            hour = triggerAt.hour.toLong()
            minute = triggerAt.minute.toLong()
            second = triggerAt.second.toLong()
        }

        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
            dateComponents = components,
            repeats = false
        )

        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = noteId.value.toString(),
            content = content,
            trigger = trigger
        )

        center.addNotificationRequest(request) { error ->
            if (error != null) {
                logger.w { "Failed to schedule iOS notification: ${error.localizedDescription}" }
            }
        }
    }

    override fun cancel(noteId: NoteId) {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(noteId.value.toString()))
    }

    override fun cancelAll() {
        center.removeAllPendingNotificationRequests()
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
}

class IosNotificationPermissionManager : NotificationPermissionManager {

    private var cachedGranted: Boolean = true

    override fun hasPermission(): Boolean = cachedGranted

    override suspend fun requestPermission(): Boolean = suspendCancellableCoroutine { continuation ->
        val options = UNAuthorizationOptionAlert or
            UNAuthorizationOptionSound or
            UNAuthorizationOptionBadge

        UNUserNotificationCenter.currentNotificationCenter()
            .requestAuthorizationWithOptions(options) { granted, _ ->
                cachedGranted = granted
                if (continuation.isActive) {
                    continuation.resume(granted)
                }
            }
    }
}
