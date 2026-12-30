package com.denchic45.template.core.notifications

import co.touchlab.kermit.Logger
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.core.di.ApplicationScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.awt.Image
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.image.BufferedImage
import java.util.concurrent.ConcurrentHashMap

class DesktopReminderScheduler(
    private val coroutineScope: ApplicationScope
) : ReminderScheduler {

    private val logger = Logger.withTag("DesktopReminderScheduler")
    private val jobs = ConcurrentHashMap<String, Job>()

    private val trayIcon: TrayIcon? by lazy {
        if (!SystemTray.isSupported()) {
            logger.w { "SystemTray is not supported on this platform; reminders will be logged only." }
            return@lazy null
        }

        runCatching {
            val image: Image = BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)
            TrayIcon(image, "Notes").apply {
                isImageAutoSize = true
                SystemTray.getSystemTray().add(this)
            }
        }.onFailure { error ->
            logger.w(error) { "Failed to initialize SystemTray icon" }
        }.getOrNull()
    }

    override fun schedule(noteId: NoteId, title: String, triggerAt: LocalDateTime) {
        val key = noteId.value.toString()
        val triggerMillis = triggerAt
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds()
        val delayMillis = triggerMillis - System.currentTimeMillis()

        cancel(noteId)

        if (delayMillis <= 0L) {
            return
        }

        val job = coroutineScope.launch {
            delay(delayMillis)
            jobs.remove(key)
            showNotification(title = title.ifBlank { "Reminder" })
        }
        jobs[key] = job
    }

    override fun cancel(noteId: NoteId) {
        jobs.remove(noteId.value.toString())?.cancel()
    }

    override fun cancelAll() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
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

    private fun showNotification(title: String) {
        val icon = trayIcon
        if (icon != null) {
            icon.displayMessage("Reminder", title, TrayIcon.MessageType.INFO)
        } else {
            logger.i { "Reminder triggered: $title" }
        }
    }
}

class DesktopNotificationPermissionManager : NotificationPermissionManager {
    override fun hasPermission(): Boolean = true
    override suspend fun requestPermission(): Boolean = true
}
